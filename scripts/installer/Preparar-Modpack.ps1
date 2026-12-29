param([switch]$Offline)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$root = $PSScriptRoot
$manifest = Get-Content -LiteralPath (Join-Path $root 'manifesto.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$manual = Join-Path $root 'arquivos-manuais'
$out = Join-Path $root 'ResenhaCraft-Modpack'
$pending = Join-Path $root 'PENDENCIAS.txt'
$zip = Join-Path $root 'ResenhaCraft-Modpack-1.0.0.zip'
$null = New-Item -ItemType Directory -Force -Path $manual,$out,(Join-Path $out 'mods'),(Join-Path $out 'resourcepacks')
function Test-Exact($Path,$Item) {
  if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) { return $false }
  if ((Get-Item -LiteralPath $Path).Length -ne [long]$Item.bytes) { return $false }
  return ((Get-FileHash -LiteralPath $Path -Algorithm SHA512).Hash -eq $Item.sha512)
}
$headers = @{'User-Agent'='ResenhaCraft-Modpack-Installer/1.0 (resenhacraft-web.vercel.app)'}
$versions = $null
$need = @($manifest.files | Where-Object { -not (Test-Path -LiteralPath (Join-Path (Join-Path $out $_.folder) $_.name)) -and -not (Test-Path -LiteralPath (Join-Path $manual $_.name)) })
if (-not $Offline -and $need.Count -gt 0) {
  Write-Host 'Consultando as versoes oficiais no Modrinth...'
  try {
    $body = @{hashes=@($need | ForEach-Object {$_.sha512});algorithm='sha512'} | ConvertTo-Json -Compress
    $versions = Invoke-RestMethod -Method Post -Uri 'https://api.modrinth.com/v2/version_files' -Headers $headers -ContentType 'application/json' -Body $body -TimeoutSec 45
  } catch { Write-Warning 'Consulta em lote indisponivel. Tentaremos individualmente.' }
}
$missing = @()
$i = 0
foreach ($item in $manifest.files) {
  $i++
  $target = Join-Path (Join-Path $out $item.folder) $item.name
  $provided = Join-Path $manual $item.name
  Write-Host ("[{0}/{1}] {2}" -f $i,$manifest.files.Count,$item.name)
  if (Test-Exact $target $item) { continue }
  if (Test-Path -LiteralPath $target) {
    Write-Warning 'Arquivo existente nao corresponde ao manifesto. Mova-o para fora da pasta de preparo.'
    $missing += $item; continue
  }
  if (Test-Exact $provided $item) { Copy-Item -LiteralPath $provided -Destination $target; continue }
  $version = $null
  if (-not $Offline) {
    if ($versions) {
      $property = $versions.PSObject.Properties[$item.sha512]
      if ($property) { $version = $property.Value }
    }
    if (-not $version) {
      try { $version = Invoke-RestMethod -Uri ("https://api.modrinth.com/v2/version_file/" + $item.sha512 + "?algorithm=sha512") -Headers $headers -TimeoutSec 20 } catch {}
    }
    $file = @($version.files | Where-Object { $_.hashes.sha512 -eq $item.sha512 -and [long]$_.size -eq [long]$item.bytes } | Select-Object -First 1)
    if ($file.Count -gt 0 -and $file[0]) {
      try {
        $uri = [Uri]$file[0].url
        if ($uri.Scheme -ne 'https' -or $uri.Host -ne 'cdn.modrinth.com') { throw 'URL inesperada.' }
        $tmp = $target + '.partial-' + [Guid]::NewGuid().ToString('N')
        try {
          Invoke-WebRequest -Uri $uri -Headers $headers -OutFile $tmp -UseBasicParsing -TimeoutSec 240
          if (-not (Test-Exact $tmp $item)) { throw 'Hash ou tamanho incorreto.' }
          Move-Item -LiteralPath $tmp -Destination $target
        } finally { if ($tmp -and (Test-Path -LiteralPath $tmp)) { Remove-Item -LiteralPath $tmp -Force } }
      } catch { Write-Warning "Download nao confirmado: $($_.Exception.Message)" }
    }
  }
  if (-not (Test-Exact $target $item)) { $missing += $item }
}
if ($missing.Count -gt 0) {
  $lines = @('RES3NHACRAFT - ARQUIVOS PENDENTES','Baixe as versoes exatas pelos canais oficiais, salve em arquivos-manuais e execute novamente.','Nao use um pacote incompleto. Os arquivos validos ja baixados serao reaproveitados.','')
  foreach ($item in $missing) {
    $lines += @($item.name, "SHA512: $($item.sha512)", "Modrinth: $($item.modrinth)", "CurseForge: $($item.curseforge)", '')
  }
  $lines | Set-Content -LiteralPath $pending -Encoding UTF8
  Write-Warning "$($missing.Count) arquivo(s) pendente(s). Abra PENDENCIAS.txt."
  exit 2
}
# Do not include unknown files in the final archive.
$expected = @($manifest.files | ForEach-Object { "$($_.folder)/$($_.name)" })
foreach ($folder in @('mods','resourcepacks')) {
  foreach ($existing in Get-ChildItem -LiteralPath (Join-Path $out $folder) -Force) {
    if ($existing.PSIsContainer -or "$folder/$($existing.Name)" -notin $expected) {
      throw "Arquivo extra na pasta de preparo: $($existing.FullName). Mova-o para fora e execute novamente."
    }
  }
}
# Copy only known config files without replacing changed files.
$configOut = Join-Path $out 'config'
$null = New-Item -ItemType Directory -Force -Path $configOut
foreach ($cfg in $manifest.configs) {
  $source = Join-Path (Join-Path $root 'config') $cfg.name
  $dest = Join-Path $configOut $cfg.name
  if (-not (Test-Exact $source $cfg)) { throw "Config de origem invalida: $($cfg.name)" }
  if (-not (Test-Path -LiteralPath $dest)) { Copy-Item -LiteralPath $source -Destination $dest }
  if (-not (Test-Exact $dest $cfg)) { throw "Config alterada: $($cfg.name). Preserve-a fora da pasta de preparo antes de continuar." }
}
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
if (Test-Path -LiteralPath $zip) {
  Write-Host 'O ZIP de saida ja existe; preservando-o. A pasta ResenhaCraft-Modpack foi validada.'
} else {
  $tempZip = $zip + '.partial-' + [Guid]::NewGuid().ToString('N')
  try {
    $archive = [IO.Compression.ZipFile]::Open($tempZip,[IO.Compression.ZipArchiveMode]::Create)
    try {
      foreach ($item in $manifest.files) {
        $path = "$($item.folder)/$($item.name)"
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,(Join-Path $out $path),$path,[IO.Compression.CompressionLevel]::Optimal) | Out-Null
      }
      foreach ($cfg in $manifest.configs) {
        $path = "config/$($cfg.name)"
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,(Join-Path $out $path),$path,[IO.Compression.CompressionLevel]::Optimal) | Out-Null
      }
      [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,(Join-Path $root 'LEIA-ME.txt'),'LEIA-ME.txt') | Out-Null
    } finally { $archive.Dispose() }
    Move-Item -LiteralPath $tempZip -Destination $zip
  } finally { if (Test-Path -LiteralPath $tempZip) { Remove-Item -LiteralPath $tempZip -Force } }
}
if (Test-Path -LiteralPath $pending) { Remove-Item -LiteralPath $pending -Force }
Write-Host 'PRONTO! Todos os 78 arquivos de mods e recursos foram validados.' -ForegroundColor Green
Write-Host "Copie mods, resourcepacks e config da pasta: $out"
Write-Host 'Nenhuma pasta do Minecraft foi alterada.'
