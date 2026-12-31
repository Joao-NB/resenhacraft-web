using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using System.Windows.Forms;
[assembly: AssemblyTitle("Res3nhaCraft Installer")]
[assembly: AssemblyDescription("Instalador do modpack Res3nhaCraft 2.1.0")]
[assembly: AssemblyCompany("Resenha Reformada")]
[assembly: AssemblyProduct("Res3nhaCraft")]
[assembly: AssemblyVersion("2.1.0.0")]
internal static class Launcher {
 static IEnumerable<string> Candidates() {
  string home=Environment.GetEnvironmentVariable("JAVA_HOME");
  if(!String.IsNullOrEmpty(home)) yield return Path.Combine(home,"bin","javaw.exe");
  string[] roots={Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86)};
  foreach(string root in roots) foreach(string sub in new[]{"Java","Eclipse Adoptium","Microsoft","Amazon Corretto","BellSoft"}) {
   string dir=Path.Combine(root,sub);
   if(!Directory.Exists(dir))continue;
   string[] ds;try{ds=Directory.GetDirectories(dir);}catch{continue;}
   Array.Sort(ds,StringComparer.OrdinalIgnoreCase);Array.Reverse(ds);
   foreach(string d in ds)yield return Path.Combine(d,"bin","javaw.exe");
  }
  foreach(string mc in new[]{Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),".minecraft","runtime"),Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),".minecraft","jre"),Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),".tlauncher","jvms")}) {
  if(Directory.Exists(mc)){string[] js;try{js=Directory.GetFiles(mc,"javaw.exe",SearchOption.AllDirectories);}catch{js=new string[0];}foreach(string j in js)yield return j;}}
  string path=Environment.GetEnvironmentVariable("PATH")??"";
  foreach(string d in path.Split(';'))if(!String.IsNullOrWhiteSpace(d))yield return Path.Combine(d.Trim('"'),"javaw.exe");
 }
 static bool Compatible(string file){
  try{
   if(!File.Exists(file))return false;
   string console=Path.Combine(Path.GetDirectoryName(file),"java.exe");if(!File.Exists(console))return false;
   var si=new ProcessStartInfo(console,"-version"){UseShellExecute=false,CreateNoWindow=true,RedirectStandardError=true,RedirectStandardOutput=true};
   using(Process p=Process.Start(si)){if(!p.WaitForExit(5000)){p.Kill();return false;}string text=p.StandardError.ReadToEnd()+p.StandardOutput.ReadToEnd();Match m=Regex.Match(text,"version \"(\\d+)");int v;return m.Success&&Int32.TryParse(m.Groups[1].Value,out v)&&v>=17;}
  }catch{return false;}
 }
 static byte[] JarBytes(){using(Stream s=Assembly.GetExecutingAssembly().GetManifestResourceStream("resenhacraft.jar")){if(s==null)throw new IOException("Instalador interno ausente.");using(MemoryStream m=new MemoryStream()){s.CopyTo(m);return m.ToArray();}}}
 [STAThread] static int Main(string[] args){
  Application.EnableVisualStyles();
  try{
   byte[] data=JarBytes();
   if(args.Length==1&&args[0]=="--self-test"){return data.Length>10000&&data[0]==80&&data[1]==75?0:2;}
   string java=null;foreach(string f in Candidates()){if(Compatible(f)){java=f;break;}}
   if(java==null){DialogResult answer=MessageBox.Show("O instalador precisa de Java 17 ou superior. Para jogar Minecraft 1.21.1, recomendamos Java 21.\n\nAbrir a página oficial do Eclipse Temurin Java 21?","Res3nhaCraft • Java necessário",MessageBoxButtons.YesNo,MessageBoxIcon.Information);if(answer==DialogResult.Yes)Process.Start("https://adoptium.net/temurin/releases/?version=21");return 1;}
   string folder=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"ResenhaCraft","installer","2.1.0");
   Directory.CreateDirectory(folder);
   string jar=Path.Combine(folder,"ResenhaCraft-"+Guid.NewGuid().ToString("N")+".jar");
   File.WriteAllBytes(jar,data);
   using(Process p=Process.Start(new ProcessStartInfo(java,"-jar \""+jar+"\""){UseShellExecute=false,CreateNoWindow=true,WorkingDirectory=folder})){
    p.WaitForExit();int code=p.ExitCode;try{File.Delete(jar);}catch{}return code;
   }
  }catch(Exception e){MessageBox.Show("Não foi possível iniciar o instalador.\n"+e.Message,"Res3nhaCraft",MessageBoxButtons.OK,MessageBoxIcon.Error);return 1;}
 }
}
