import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.awt.datatransfer.StringSelection;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.zip.*;
import javax.imageio.ImageIO;
import static java.nio.file.StandardCopyOption.*;

public class ResenhaInstaller {
 static final String VERSION="2.1.0", MC="1.21.1", LOADER="21.1.269", IP="res3nhacraft.mcsh.gg";
 static final Color BG=new Color(15,25,20), PANEL=new Color(24,39,30), LINE=new Color(65,85,58), GREEN=new Color(148,193,93), GOLD=new Color(216,188,121), FG=new Color(239,241,225), MUTED=new Color(164,181,159);
 static final Path HOME=Path.of(System.getProperty("user.home")), STORE=HOME.resolve(".resenhacraft"), CACHE=STORE.resolve("cache");
 static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NEVER).build();
 record Entry(String folder,String name,long size,String hash,String url){String rel(){return folder+"/"+name;}}
 static List<Entry> entries() throws Exception {
  List<Entry> a=new ArrayList<>(); for(String s:resource("manifest.tsv").split("\\R")){ if(s.isBlank())continue; String[] f=s.split("\t",-1);
   if(f.length!=5||!Set.of("mods","resourcepacks").contains(f[0])||f[1].contains("/")||f[1].contains("\\")||f[1].equals("..")||!f[3].matches("[0-9a-f]{128}"))throw new IOException("Manifesto inválido");
   a.add(new Entry(f[0],f[1],Long.parseLong(f[2]),f[3],f[4])); }
  if(a.size()!=109 || a.stream().map(Entry::rel).distinct().count()!=a.size())throw new IOException("Manifesto incompleto"); return a;
 }
 static String resource(String name)throws IOException{try(InputStream in=ResenhaInstaller.class.getResourceAsStream("/"+name)){if(in==null)throw new FileNotFoundException(name);return new String(in.readAllBytes(),StandardCharsets.UTF_8);}}
 static Path minecraft(){return ProfileDiscovery.roots(HOME,System.getenv()).get(0);}
 static boolean exactJson(Path p){return ProfileDiscovery.exact(p);}
 static List<ProfileDiscovery.Profile> profiles(){return ProfileDiscovery.discover(HOME,System.getenv());}
 record Audit(int ready,int missing,int repair,int extras,long bytes){
  String message(){return ready+" de 109 arquivos corretos  •  "+missing+" faltando  •  "+repair+" a corrigir"+(extras>0?"  •  "+extras+" extras a guardar":"");}
 }
 static Audit audit(Path target,List<Entry> all)throws Exception{
  int ready=0,missing=0,repair=0,extras=0;long bytes=0;
  for(Entry e:all){Path p=safe(target,e.rel());if(verified(p,e))ready++;else {if(Files.exists(p))repair++;else missing++;bytes+=e.size;}}
  Set<String> expected=new HashSet<>();for(Entry e:all)expected.add(e.rel());for(String dir:List.of("mods","resourcepacks")){Path folder=safe(target,dir);if(Files.isDirectory(folder))try(var files=Files.list(folder)){extras+=(int)files.filter(f->!expected.contains(dir+"/"+f.getFileName())).count();}}
  return new Audit(ready,missing,repair,extras,bytes);
 }
 static boolean globalDirectory(Path p){for(Path r:ProfileDiscovery.roots(HOME,System.getenv()))for(Path q:List.of(r,r.resolve("versions"),r.resolve("libraries"),r.resolve("assets"),r.resolve("saves")))if(p.equals(q.toAbsolutePath().normalize()))return true;return false;}
 static Path validateTarget(Path p)throws IOException{
  p=p.toAbsolutePath().normalize();Path mc=minecraft().toAbsolutePath().normalize();
  if(p.getParent()==null||p.equals(HOME)||globalDirectory(p)||p.equals(mc.resolve("versions"))||p.equals(mc.resolve("libraries"))||p.equals(STORE)||p.startsWith(STORE)||p.getNameCount()<2)throw new IOException("Selecione a pasta exclusiva do perfil, nunca a .minecraft inteira.");
  // Existing arbitrary locations need a recognizable game directory or a dedicated ResenhaCraft folder.
  String n=p.getFileName().toString().toLowerCase(Locale.ROOT);
  boolean dedicated=n.contains("resenhacraft")||n.contains("res3nhacraft");
  if(!dedicated && ProfileDiscovery.manual(p,List.of())==null && !Files.isDirectory(p.resolve("mods")) && !Files.isRegularFile(p.resolve("options.txt")))throw new IOException("Escolha uma pasta de perfil existente ou uma pasta chamada ResenhaCraft.");
  if(Files.exists(p)&&!Files.isDirectory(p))throw new IOException("O destino não é uma pasta.");
  for(Path q=p;q!=null;q=q.getParent())if(Files.isSymbolicLink(q))throw new IOException("Destino com link simbólico não é permitido.");
  return p;
 }
 static Path safe(Path base,String rel)throws IOException{
  Path p=base.resolve(rel).normalize(); if(!p.startsWith(base))throw new IOException("Caminho fora do perfil");
  for(Path q=p;q!=null&&q.startsWith(base);q=q.getParent())if(Files.isSymbolicLink(q))throw new IOException("Link simbólico: "+q.getFileName()); return p;
 }
 static boolean verified(Path p,Entry e){try{if(!Files.isRegularFile(p)||Files.size(p)!=e.size)return false;MessageDigest d=MessageDigest.getInstance("SHA-512");try(InputStream in=Files.newInputStream(p)){byte[] b=new byte[65536];for(int n;(n=in.read(b))!=-1;)d.update(b,0,n);}return HexFormat.of().formatHex(d.digest()).equals(e.hash);}catch(Exception x){return false;}}
 static Map<?,?> asMap(Object v){return v instanceof Map<?,?> m?m:Map.of();}
 static Map<String,String> lookup(List<Entry> list, Consumer<String> log){
  Map<String,String> urls=new HashMap<>();for(Entry e:list)if(!e.url.isEmpty())urls.put(e.hash,e.url);
  List<Entry> need=list.stream().filter(e->!urls.containsKey(e.hash)).toList();
  if(need.isEmpty())return urls;
  for(int offset=0;offset<need.size();offset+=30){List<Entry> batch=need.subList(offset,Math.min(offset+30,need.size()));
  try{
   String body="{\"algorithm\":\"sha512\",\"hashes\":["+String.join(",",batch.stream().map(e->"\""+e.hash+"\"").toList())+"]}";
   HttpRequest req=HttpRequest.newBuilder(URI.create("https://api.modrinth.com/v2/version_files")).timeout(Duration.ofSeconds(45)).header("User-Agent","ResenhaCraft/2.0 installer (Joao-NB/resenhacraft-web)").header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
   var resp=HTTP.send(req,HttpResponse.BodyHandlers.ofString());if(resp.statusCode()!=200)throw new IOException("HTTP "+resp.statusCode());
   Map<?,?> result=asMap(new Json(resp.body()).parse());
   for(Entry e:batch){Map<?,?> v=asMap(result.get(e.hash));if(v.get("files") instanceof List<?> fs)for(Object f:fs){Map<?,?> file=asMap(f);if(e.hash.equals(asMap(file.get("hashes")).get("sha512")) && file.get("url") instanceof String s&&allowed(URI.create(s)))urls.put(e.hash,s);}}
   log.accept("Fontes oficiais encontradas: "+urls.size()+" de "+list.size());
  }catch(Exception e){log.accept("Consulta online indisponível: "+e.getMessage());}}return urls;
 }
 static boolean allowed(URI uri){return "https".equals(uri.getScheme())&&Set.of("cdn.modrinth.com","edge.forgecdn.net","mediafilez.forgecdn.net","media.forgecdn.net").contains(uri.getHost())&&uri.getUserInfo()==null;}
 static void download(String url,Path dest,Entry e)throws Exception{
  URI uri=URI.create(url);for(int redirects=0;redirects<4;redirects++){if(!allowed(uri))throw new IOException("Origem não autorizada");
   var response=HTTP.send(HttpRequest.newBuilder(uri).timeout(Duration.ofMinutes(4)).header("User-Agent","ResenhaCraft/2.0 installer").GET().build(),HttpResponse.BodyHandlers.ofInputStream());
   try(InputStream in=response.body()){
    if(response.statusCode()/100==3){uri=uri.resolve(response.headers().firstValue("location").orElseThrow());continue;}
    if(response.statusCode()!=200)throw new IOException("HTTP "+response.statusCode());copyLimited(in,dest,e.size);return;
   }
  }throw new IOException("Redirecionamentos demais");
 }
 static void copyLimited(InputStream in,Path dest,long size)throws IOException{try(OutputStream out=Files.newOutputStream(dest)){byte[] b=new byte[65536];long total=0;for(int n;(n=in.read(b))!=-1;){total+=n;if(total>size)throw new IOException("Tamanho acima do manifesto");out.write(b,0,n);}if(total!=size)throw new IOException("Arquivo incompleto");}}
 static void stage(Path target,Path source,List<Entry> all,Consumer<String> log,Consumer<Integer> progress)throws Exception{
  Files.createDirectories(CACHE); List<Entry> missing=new ArrayList<>();int done=0;int reused=0;log.accept("Verificando arquivos existentes e cache...");
  try(ZipFile zip=source!=null&&Files.isRegularFile(source)?new ZipFile(source.toFile()):null){
   for(Entry e:all){Path cached=CACHE.resolve(e.hash); if(!verified(cached,e)){
     Path existing=safe(target,e.rel());Path src=source!=null&&Files.isDirectory(source)?source.resolve(e.rel()):null;
     if(verified(existing,e))Files.copy(existing,cached,REPLACE_EXISTING);
     else if(src!=null&&verified(src,e))Files.copy(src,cached,REPLACE_EXISTING);
     else if(source!=null&&Files.isDirectory(source)&&verified(source.resolve(e.name),e))Files.copy(source.resolve(e.name),cached,REPLACE_EXISTING);
     else if(zip!=null){ZipEntry z=zip.getEntry(e.rel());if(z!=null&&!z.isDirectory()){try(InputStream in=zip.getInputStream(z)){copyLimited(in,cached,e.size);}catch(Exception ignored){}}}
    }
    if(!verified(cached,e))missing.add(e);else {done++;reused++;}
    progress.accept(done*80/all.size());
   }
  }
  log.accept(reused+" arquivos reutilizados; "+missing.size()+" precisam ser obtidos.");
  if(!missing.isEmpty()){
   log.accept("Arquivos a obter: "+missing.size()+". Consultando Modrinth...");
   Map<String,String> urls=lookup(missing,log);
   for(Entry e:missing){String u=urls.get(e.hash);if(u==null)continue;Path cache=CACHE.resolve(e.hash),tmp=CACHE.resolve(e.hash+".part");
     try{log.accept("Baixando "+e.name);download(u,tmp,e);if(!verified(tmp,e))throw new IOException("SHA-512 divergente");Files.move(tmp,cache,REPLACE_EXISTING);done++;progress.accept(done*80/all.size());}catch(Exception x){log.accept("Pendente: "+e.name+" ("+x.getMessage()+")");}
   }
  }
  List<Entry> remaining=all.stream().filter(e->!verified(CACHE.resolve(e.hash),e)).toList();
  if(!remaining.isEmpty()){
   Path report=STORE.resolve("PENDENCIAS.txt");StringBuilder sb=new StringBuilder("Adicione os arquivos EXATOS à pasta local e selecione-a no instalador.\n");
   for(Entry e:remaining){sb.append("\n").append(e.name).append("\nSHA-512: ").append(e.hash).append("\nhttps://modrinth.com/discover?query=").append(URLEncoder.encode(e.name,StandardCharsets.UTF_8)).append("\nhttps://www.curseforge.com/minecraft/search?search=").append(URLEncoder.encode(e.name,StandardCharsets.UTF_8)).append("\n");}
   Files.writeString(report,sb.toString());throw new IOException(remaining.size()+" arquivo(s) pendente(s). Nada foi alterado no jogo. Relatório: "+report);
  }
 }
 static String mergeOptions(String old,String keys,String defaults){
  LinkedHashMap<String,String> lines=new LinkedHashMap<>();List<String> other=new ArrayList<>();
  for(String line:old.split("\\R")){int k=line.indexOf(':');if(k>0)lines.put(line.substring(0,k),line);else if(!line.isBlank())other.add(line);}
  for(String line:defaults.split("\\R")){int k=line.indexOf(':');if(k>0)lines.putIfAbsent(line.substring(0,k),line);}
  lines.keySet().removeIf(k->k.startsWith("key_")&&(k.toLowerCase(Locale.ROOT).contains("particular")||k.toLowerCase(Locale.ROOT).contains("visuality")||k.toLowerCase(Locale.ROOT).contains("ambientsounds")));
  for(String line:keys.split("\\R")){int k=line.indexOf(':');if(k>0){String key=line.substring(0,k);if(key.equals("resourcePacks")||key.equals("incompatibleResourcePacks"))lines.putIfAbsent(key,line);else lines.put(key,line);}}
  return String.join("\n",other)+(other.isEmpty()?"":"\n")+String.join("\n",lines.values())+"\n";
 }
 static void install(Path input,Path src,List<Entry> all,Consumer<String> log,Consumer<Integer> progress)throws Exception{
  Path target=validateTarget(input);Audit before=audit(target,all);log.accept(before.message());if(before.ready()!=all.size()||before.extras()!=0)stage(target,src,all,log,progress);else {log.accept("Todos os arquivos já estão corretos. Nenhum download necessário.");progress.accept(80);}
  // Prepare all replacements before changing a single live file.
  Files.createDirectories(target);String stamp=Long.toString(System.currentTimeMillis());
  Path stage=safe(target,".resenha-stage-"+stamp),backup=safe(target,".resenha-backup-"+stamp);Files.createDirectories(stage);
  if(before.ready()!=all.size()||before.extras()!=0)for(Entry e:all){Path p=safe(stage,e.rel());Files.createDirectories(p.getParent());Files.copy(CACHE.resolve(e.hash),p);if(!verified(p,e))throw new IOException("Falha de verificação de "+e.name);}
  List<String> configs=resource("configs.txt").lines().filter(s->!s.isBlank()).toList();
  for(String f:configs){
   Path p=safe(stage,f);Files.createDirectories(p.getParent());
   String content=resource(f);Path live=safe(target,f);
   if(Files.isRegularFile(live)){
    String key=null,value=null;
    if(f.equals("config/lambdynlights.toml")){key="mode";value="\"fast\"";}
    if(f.equals("config/xaero/minimap/profiles/default.cfg")){key="display_radar";value="false";}
    if(f.equals("config/xaero/world-map/profiles/default.cfg")){key="display_minimap_radar";value="false";}
    if(key!=null){
     String original=Files.readString(live);String pattern="(?m)^([ \t]*"+key+"[ \t]*=[ \t]*).*";
     // Do not discard any existing preferences. If the key is not present, retain the existing file.
     content=original.replaceFirst(pattern,"$1"+value);
    }
   }
   Files.writeString(p,content);
  }
  Path options=safe(target,"options.txt");String old=Files.isRegularFile(options)?Files.readString(options):"";
  Files.writeString(stage.resolve("options.txt"),mergeOptions(old,resource("keys.txt")+"\n"+resource("performance.txt"),resource("defaults.txt")));
  List<String> changes=new ArrayList<>();if(before.ready()!=all.size()||before.extras()!=0){changes.add("mods");changes.add("resourcepacks");}changes.add("options.txt");changes.addAll(configs);
  List<String> backed=new ArrayList<>(),applied=new ArrayList<>();Files.createDirectories(backup);
  try{
   for(String rel:changes){Path live=safe(target,rel),fresh=safe(stage,rel),save=safe(backup,rel);
    if(Files.exists(live,LinkOption.NOFOLLOW_LINKS)){Files.createDirectories(save.getParent());Files.move(live,save);backed.add(rel);}
    Files.createDirectories(live.getParent());Files.move(fresh,live);applied.add(rel);
   }
   for(String retired:List.of("config/visuality","config/particular-common.toml","config/ambientsounds-client.json")){Path live=safe(target,retired);if(Files.exists(live,LinkOption.NOFOLLOW_LINKS)){Path save=safe(backup,retired);Files.createDirectories(save.getParent());Files.move(live,save);backed.add(retired);}}
   Audit verifiedFinal=audit(target,all);if(verifiedFinal.ready()!=all.size()||verifiedFinal.extras()!=0)throw new IOException("Verificação final não corresponde ao manifesto.");
   Files.writeString(backup.resolve("LEIA-ME.txt"),"Backup anterior à instalação. Preserve esta pasta. Para restaurar, feche o jogo e restaure os arquivos no diretório original.\n");
  }catch(Exception failure){
   try{Collections.reverse(applied);for(String rel:applied){Path live=safe(target,rel),p=safe(stage,"falha/"+rel);Files.createDirectories(p.getParent());Files.move(live,p);}
    Collections.reverse(backed);for(String rel:backed){Path live=safe(target,rel);Files.createDirectories(live.getParent());Files.move(safe(backup,rel),live);}
   }catch(Exception rollback){failure.addSuppressed(rollback);throw new IOException("Falha na instalação e restauração parcial. Preserve o backup: "+backup,failure);}
   throw new IOException("Instalação revertida: "+failure.getMessage(),failure);
  }
  progress.accept(100);log.accept("Backup: "+backup);log.accept("Pronto! Abra o perfil NeoForge "+LOADER+" usando Java 21.");
 }
 static JPanel panel(LayoutManager m,Color c){JPanel p=new JPanel(m);p.setBackground(c);return p;}
 static JLabel label(String s,int size,Color c,boolean bold){JLabel l=new JLabel(s);l.setForeground(c);l.setFont(new Font("SansSerif",bold?Font.BOLD:Font.PLAIN,size));return l;}
 static JButton button(String s,boolean primary){JButton b=new JButton(s);b.setFont(new Font("SansSerif",Font.BOLD,13));b.setForeground(primary?BG:FG);b.setBackground(primary?GREEN:new Color(39,54,42));b.setFocusPainted(true);b.setBorder(new CompoundBorder(new LineBorder(primary?GOLD:LINE,2),new EmptyBorder(7,13,7,13)));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;}
 static void browse(String url){try{Desktop.getDesktop().browse(URI.create(url));}catch(Exception e){JOptionPane.showMessageDialog(null,url);}}
 static class Screen{
  final JPanel root=panel(new BorderLayout(0,0),BG);final JTextField target=new JTextField(""),source=new JTextField("");final JTextArea log=new JTextArea(5,60);final JProgressBar bar=new JProgressBar(0,100);
  final JButton start=button("INSTALAR / ATUALIZAR",true),choose=button("Escolher pasta",false),local=button("Usar ZIP ou pasta",false),auto=button("Detectar novamente",false),clear=button("Limpar",false),neo=button("Instalar NeoForge",false),ip=button("Copiar IP",false);
  final JLabel status=label("Escolha o perfil correto",15,GREEN,true),detected=label("",12,MUTED,false),auditLabel=label("Aguardando verificação",13,GOLD,true);
  final JComboBox<ProfileDiscovery.Profile> selector=new JComboBox<>();final JFrame window;List<ProfileDiscovery.Profile> candidates=List.of();ProfileDiscovery.Profile selected;boolean working=false,refreshing=false;
  Screen(JFrame f,boolean discover)throws Exception{
   window=f;root.setBorder(new EmptyBorder(16,25,16,25));
   JPanel top=panel(new BorderLayout(18,0),BG);top.setBorder(new EmptyBorder(0,0,10,0));
   JLabel icon=new JLabel(new ImageIcon(ImageIO.read(ResenhaInstaller.class.getResource("/icon.png")).getScaledInstance(64,64,Image.SCALE_SMOOTH)));top.add(icon,BorderLayout.WEST);
   JPanel titles=panel(new BorderLayout(),BG);JPanel titleStack=panel(null,BG);titleStack.setLayout(new BoxLayout(titleStack,BoxLayout.Y_AXIS));titles.add(titleStack,BorderLayout.CENTER);titleStack.add(label("RES3NHACRAFT",28,GOLD,true));titleStack.add(label("Seu portal para a aventura",16,FG,true));titleStack.add(label("Minecraft Java 1.21.1   •   NeoForge 21.1.269   •   "+VERSION,12,MUTED,false));top.add(titles,BorderLayout.CENTER);root.add(top,BorderLayout.NORTH);
   JPanel center=panel(new GridBagLayout(),PANEL);center.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(13,20,13,20)));root.add(center,BorderLayout.CENTER);
   GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(2,0,2,0);g.anchor=GridBagConstraints.NORTHWEST;
   center.add(label("1. Perfil de jogo",18,FG,true),g);g.gridy++;center.add(label("Selecione um perfil confirmado. Nenhuma pasta global será alterada.",12,MUTED,false),g);g.gridy++;
   selector.setFont(new Font("SansSerif",Font.PLAIN,13));selector.setBackground(BG);selector.setForeground(FG);selector.setPreferredSize(new Dimension(200,36));
   JPanel t=panel(new BorderLayout(8,0),PANEL);t.add(selector);JPanel actions=panel(new FlowLayout(FlowLayout.RIGHT,5,0),PANEL);actions.add(auto);actions.add(choose);t.add(actions,BorderLayout.EAST);center.add(t,g);g.gridy++;
   styleField(target);target.setEditable(false);center.add(target,g);g.gridy++;center.add(detected,g);g.gridy++;
   g.insets=new Insets(7,0,3,0);center.add(label("2. Verificação inteligente",18,FG,true),g);g.gridy++;g.insets=new Insets(2,0,2,0);center.add(auditLabel,g);g.gridy++;
   center.add(label("Somente arquivos faltantes ou incorretos serão obtidos. Extras ficam no backup.",12,MUTED,false),g);g.gridy++;
   JPanel advanced=panel(new BorderLayout(8,0),PANEL);styleField(source);source.setToolTipText("Opcional: pacote offline fornecido pela administração");advanced.add(source);JPanel src=panel(new FlowLayout(FlowLayout.RIGHT,5,0),PANEL);src.add(local);src.add(clear);advanced.add(src,BorderLayout.EAST);center.add(advanced,g);g.gridy++;
   center.add(label("Origem offline opcional — deixe em branco para baixar automaticamente.",11,MUTED,false),g);g.gridy++;
   g.insets=new Insets(7,0,4,0);center.add(label("3. Instalar e jogar",18,FG,true),g);g.gridy++;g.insets=new Insets(2,0,2,0);center.add(status,g);g.gridy++;
   bar.setForeground(GREEN);bar.setBackground(BG);bar.setStringPainted(true);bar.setBorder(new LineBorder(LINE));center.add(bar,g);g.gridy++;g.weighty=1;g.fill=GridBagConstraints.BOTH;
   log.setEditable(false);log.setBackground(BG);log.setForeground(MUTED);log.setFont(new Font("Monospaced",Font.PLAIN,12));log.setLineWrap(true);log.setWrapStyleWord(true);log.setText("Feche o Minecraft e o launcher antes de instalar.\nSeus mundos, contas e saves não são apagados.\n");JScrollPane scroll=new JScrollPane(log);scroll.setBorder(new LineBorder(LINE));center.add(scroll,g);
   JPanel bottom=panel(new BorderLayout(7,0),BG);bottom.setBorder(new EmptyBorder(14,0,0,0));JPanel help=panel(new FlowLayout(FlowLayout.LEFT,6,0),BG);help.add(neo);help.add(ip);bottom.add(help,BorderLayout.WEST);bottom.add(start,BorderLayout.EAST);root.add(bottom,BorderLayout.SOUTH);
   selector.addActionListener(e->{if(!refreshing&&selector.getSelectedItem() instanceof ProfileDiscovery.Profile p){select(p);scan();}});choose.addActionListener(e->chooseProfile());local.addActionListener(e->pickSource());clear.addActionListener(e->source.setText(""));auto.addActionListener(e->discover());
   neo.addActionListener(e->browse("https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.269/neoforge-21.1.269-installer.jar"));ip.addActionListener(e->{Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(IP),null);status.setText("IP copiado: "+IP);});start.addActionListener(e->run());
   start.setEnabled(false);if(discover)discover();
  }
  void styleField(JTextField f){f.setBackground(BG);f.setForeground(FG);f.setCaretColor(FG);f.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(9,9,9,9)));f.setFont(new Font("SansSerif",Font.PLAIN,13));}
  void select(ProfileDiscovery.Profile p){selected=p;target.setText(p.dir().toString());detected.setText(p.create()?"Novo perfil isolado será criado automaticamente.":"Versão e pasta confirmadas: Minecraft "+MC+" / NeoForge "+LOADER);start.setEnabled(!working);neo.setVisible(false);}
  void busy(boolean enabled){working=enabled;for(JComponent b:List.of(selector,choose,local,auto,clear,source,neo))b.setEnabled(!enabled);start.setEnabled(!enabled&&selected!=null);}
  void discover(){
   busy(true);selected=null;start.setEnabled(false);status.setText("Procurando perfis compatíveis...");
   new SwingWorker<List<ProfileDiscovery.Profile>,Void>(){
    protected List<ProfileDiscovery.Profile> doInBackground(){return profiles();}
    protected void done(){try{candidates=get();refreshing=true;selector.removeAllItems();for(var p:candidates)selector.addItem(p);refreshing=false;busy(false);
      if(candidates.isEmpty()){target.setText("");detected.setText("Nenhum perfil NeoForge 21.1.269 confirmado.");auditLabel.setText("Instale a versão exata, depois detecte novamente.");status.setText("Preparação necessária");neo.setVisible(true);start.setEnabled(false);return;}
      select(candidates.get(0));scan();
     }catch(Exception e){busy(false);status.setText("Não foi possível localizar os perfis.");}}
   }.execute();
  }
  void chooseProfile(){
   JFileChooser fc=new JFileChooser();fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
   if(fc.showOpenDialog(window)==JFileChooser.APPROVE_OPTION){Path dir=fc.getSelectedFile().toPath();ProfileDiscovery.Profile p=ProfileDiscovery.manual(dir,candidates);
    if(p==null){JOptionPane.showMessageDialog(window,"Não foi possível confirmar Minecraft 1.21.1 e NeoForge 21.1.269 nesta pasta. Selecione o perfil/instância do launcher, não a pasta global.","Perfil não confirmado",JOptionPane.WARNING_MESSAGE);return;}
    refreshing=true;selector.addItem(p);selector.setSelectedItem(p);refreshing=false;select(p);scan();
   }
  }
  void pickSource(){JFileChooser fc=new JFileChooser();fc.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);if(fc.showOpenDialog(window)==JFileChooser.APPROVE_OPTION)source.setText(fc.getSelectedFile().toString());}
  void showAudit(Audit a){auditLabel.setText(a.message());status.setText(a.ready()==109&&a.extras()==0?"Modpack completo. Você pode reinstalar as configurações.":"Pronto para instalar somente o necessário.");bar.setValue(0);start.setEnabled(!working&&selected!=null);log.setText("Verificação concluída.\n"+(a.bytes()/1024/1024)+" MiB de arquivos ausentes ou diferentes (antes de consultar o cache).\nO instalador preserva seus mundos e guarda os arquivos substituídos.\n");}
  void scan(){if(selected==null)return;final Path targetPath=selected.dir();busy(true);status.setText("Verificando os arquivos do perfil...");auditLabel.setText("Comparando tamanhos e SHA-512...");bar.setIndeterminate(true);
   new SwingWorker<Audit,Void>(){protected Audit doInBackground()throws Exception{return audit(validateTarget(targetPath),entries());}protected void done(){bar.setIndeterminate(false);busy(false);try{showAudit(get());}catch(Exception e){selected=null;start.setEnabled(false);status.setText("Pasta não pôde ser verificada.");log.setText(String.valueOf(e.getCause()));}}}.execute();}
  void finished(){busy(false);bar.setValue(100);auditLabel.setText("109 de 109 arquivos verificados  •  0 pendências");status.setText("Tudo pronto! Abra o perfil no seu launcher.");log.setText("Instalação concluída.\n104 mods e 5 pacotes de recursos validados.\nConfigurações e teclas aplicadas; backup guardado.\nAbra o perfil ResenhaCraft e entre em: "+IP+"\n");}
  void run(){
   try{
    if(selected==null)return;ProfileDiscovery.Profile chosen=selected;Path p=validateTarget(chosen.dir()),src=source.getText().isBlank()?null:Path.of(source.getText()).toAbsolutePath().normalize();if(src!=null&&!Files.exists(src))throw new IOException("Origem local não encontrada.");
    if(!chosen.create()&&ProfileDiscovery.manual(p,profiles())==null)throw new IOException("O perfil mudou. Detecte novamente.");
    String msg="Feche o Minecraft e o launcher antes de continuar.\n\nDestino: "+p+"\n\nArquivos extras e substituídos serão guardados em backup. Mundos e contas serão preservados.";
    if(chosen.create())msg+="\nO Minecraft Launcher terá um novo perfil ResenhaCraft.";
    if(JOptionPane.showConfirmDialog(window,msg,"Confirmar instalação",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
    busy(true);bar.setValue(0);log.setText("");status.setText("Baixando e verificando arquivos...");
    new SwingWorker<Void,String>(){
     protected Void doInBackground()throws Exception{install(p,src,entries(),this::publish,this::setProgress);ProfileDiscovery.create(chosen);return null;}
     protected void process(List<String> chunks){for(String s:chunks)log.append(s+"\n");log.setCaretPosition(log.getDocument().getLength());}
     protected void done(){busy(false);try{get();finished();}catch(Exception e){Throwable x=e.getCause()!=null?e.getCause():e;status.setText("Instalação não concluída — veja o relatório.");log.append("\n"+x.getMessage()+"\n");JOptionPane.showMessageDialog(window,x.getMessage(),"Atenção",JOptionPane.WARNING_MESSAGE);}}
     {addPropertyChangeListener(e->{if(e.getPropertyName().equals("progress"))bar.setValue((int)e.getNewValue());});}
    }.execute();
   }catch(Exception e){JOptionPane.showMessageDialog(window,e.getMessage(),"Atenção",JOptionPane.WARNING_MESSAGE);}
  }
 }
 // Small JSON parser, only used for API and launcher metadata. Never evaluates data as code.
 static class Json{
  final String s;int i;Json(String s){this.s=s;}void ws(){while(i<s.length()&&Character.isWhitespace(s.charAt(i)))i++;}char next(){ws();return s.charAt(i);}
  Object parse(){Object v=value();ws();if(i!=s.length())throw new IllegalArgumentException("JSON extra");return v;}
  Object value(){char c=next();if(c=='{'){i++;Map<String,Object> m=new HashMap<>();if(next()=='}'){i++;return m;}while(true){String k=str();if(next()!=':')throw new IllegalArgumentException();i++;m.put(k,value());char n=next();i++;if(n=='}')return m;if(n!=',')throw new IllegalArgumentException();}}
   if(c=='['){i++;List<Object> a=new ArrayList<>();if(next()==']'){i++;return a;}while(true){a.add(value());char n=next();i++;if(n==']')return a;if(n!=',')throw new IllegalArgumentException();}}
   if(c=='"')return str();int b=i;while(i<s.length()&&",]} \t\r\n".indexOf(s.charAt(i))<0)i++;String x=s.substring(b,i);if(x.equals("true"))return true;if(x.equals("false"))return false;if(x.equals("null"))return null;return new java.math.BigDecimal(x);
  }
  String str(){if(next()!='"')throw new IllegalArgumentException();i++;StringBuilder b=new StringBuilder();while(i<s.length()){char c=s.charAt(i++);if(c=='"')return b.toString();if(c=='\\'){c=s.charAt(i++);switch(c){case 'u':b.append((char)Integer.parseInt(s.substring(i,i+4),16));i+=4;break;case 'n':b.append('\n');break;case 'r':b.append('\r');break;case 't':b.append('\t');break;case 'b':b.append('\b');break;case 'f':b.append('\f');break;default:b.append(c);}}else b.append(c);}throw new IllegalArgumentException("JSON incompleto");}
 }
 static void snapshot(JPanel root,Path file)throws IOException{root.setSize(940,740);layout(root);BufferedImage image=new BufferedImage(root.getWidth(),root.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();root.printAll(g);g.dispose();ImageIO.write(image,"png",file.toFile());}
 static void layout(Component c){if(c instanceof Container x){x.doLayout();for(Component child:x.getComponents())layout(child);}}

 static void terminalHelp(){
  System.out.println("Res3nhaCraft - instalador 2.1.1 (modpack 2.1.0)");
  System.out.println("java -jar ResenhaCraft-Installer.jar --terminal");
  System.out.println("  --list-profiles           listar perfis compatíveis sem alterar arquivos");
  System.out.println("  --profile \"PASTA\"        selecionar um perfil confirmado");
  System.out.println("  --source \"ZIP ou pasta\"  usar arquivos locais, se necessário");
  System.out.println("  --help                   mostrar a ajuda");
 }
 static String ask(BufferedReader reader,String prompt)throws IOException{
  System.out.print(prompt);System.out.flush();String answer=reader.readLine();
  if(answer==null)throw new EOFException("Entrada encerrada. Nenhum arquivo foi alterado nesta etapa.");
  return answer.trim();
 }
 static void printProfiles(List<ProfileDiscovery.Profile> found){
  for(int i=0;i<found.size();i++){var p=found.get(i);System.out.println("  "+(i+1)+") "+p.label()+"\n     "+p.dir());}
 }
 static void profileHelp(){
  System.out.println("Nenhum perfil confirmado para Minecraft "+MC+" / NeoForge "+LOADER+".");
  System.out.println("1. Abra o launcher gráfico e instale Minecraft Java "+MC+" com NeoForge "+LOADER+".");
  System.out.println("2. Se usar Prism Launcher ou Modrinth App, crie uma instância com essas versões.");
  System.out.println("3. Feche o launcher e execute o instalador novamente.");
  System.out.println("NeoForge oficial: https://neoforged.net/");
  System.out.println("Se usar um diretório personalizado, informe o caminho da instância pelo terminal.");
 }
 static int terminal(String[] args)throws Exception{
  boolean list=false;Path requested=null,source=null;
  for(int i=0;i<args.length;i++){
   switch(args[i]){
    case "--terminal" -> {}
    case "--help","-h" -> {terminalHelp();return 0;}
    case "--list-profiles" -> list=true;
    case "--profile" -> {if(++i>=args.length)throw new IOException("Informe o caminho após --profile.");requested=Path.of(args[i]);}
    case "--source" -> {if(++i>=args.length)throw new IOException("Informe o caminho após --source.");source=Path.of(args[i]).toAbsolutePath().normalize();}
    default -> throw new IOException("Opção desconhecida: "+args[i]+". Use --help.");
   }
  }
  System.out.println("\nRES3NHACRAFT | Instalação pelo terminal");
  System.out.println("Minecraft "+MC+" | NeoForge "+LOADER+" | Modpack 2.1.0");
  System.out.println("Use Java 21 para jogar. O instalador não precisa de interface gráfica, sudo ou X11.\n");
  List<ProfileDiscovery.Profile> found=profiles();
  printProfiles(found);
  if(list){if(found.isEmpty())profileHelp();return 0;}
  BufferedReader reader=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8));
  ProfileDiscovery.Profile chosen=null;
  if(requested!=null){
   chosen=ProfileDiscovery.manual(requested,found);
   if(chosen==null)throw new IOException("Não foi possível confirmar a pasta informada e a versão exata do NeoForge.");
  }else{
   if(found.isEmpty())profileHelp();
   while(chosen==null){
    String answer=ask(reader,found.isEmpty()?"Caminho completo do perfil (ou q para sair): ":"Escolha o número do perfil, p para informar outro caminho, ou q para sair: ");
    if(answer.equalsIgnoreCase("q")){System.out.println("Cancelado.");return 0;}
    if(answer.equalsIgnoreCase("p"))answer=ask(reader,"Caminho completo do perfil: ");
    if(answer.equalsIgnoreCase("q"))return 0;
    if(answer.isEmpty())continue;
    try{
     if(answer.matches("[0-9]+")){int n=Integer.parseInt(answer);if(n>=1&&n<=found.size())chosen=found.get(n-1);}
     else{
      if(answer.startsWith("~/"))answer=HOME.resolve(answer.substring(2)).toString();
      if(answer.length()>1&&answer.startsWith("\"")&&answer.endsWith("\""))answer=answer.substring(1,answer.length()-1);
      chosen=ProfileDiscovery.manual(Path.of(answer),found);
     }
    }catch(IllegalArgumentException ignored){}
    if(chosen==null)System.out.println("Perfil inválido. Confirme Minecraft "+MC+" e NeoForge "+LOADER+".");
   }
  }
  Path target=validateTarget(chosen.dir());
  if(source!=null&&!Files.exists(source))throw new IOException("Origem local não encontrada: "+source);
  List<Entry> all=entries();Audit before=audit(target,all);
  System.out.println("\nDestino confirmado: "+target);
  System.out.println(before.message());
  System.out.printf(Locale.ROOT,"Arquivos faltantes ou incorretos: %.1f MiB (o cache pode reduzir o download).%n",before.bytes()/1048576.0);
  if(chosen.create())System.out.println("Será criado um perfil ResenhaCraft isolado no Minecraft Launcher.");
  System.out.println("Feche o Minecraft e o launcher. Extras e arquivos substituídos serão guardados em backup; saves preservados.");
  String confirm=ask(reader,"Instalar neste perfil? [s/N]: ");
  if(!Set.of("s","sim","y","yes").contains(confirm.toLowerCase(Locale.ROOT))){System.out.println("Cancelado. Nada alterado no perfil.");return 0;}
  if(ProfileDiscovery.manual(target,profiles())==null)throw new IOException("O perfil mudou. Execute o instalador novamente.");
  int[] last={-10};
  install(target,source,all,System.out::println,n->{if(n==100||n>=last[0]+10){System.out.println("Progresso: "+n+"%");last[0]=n;}});
  ProfileDiscovery.create(chosen);
  Audit after=audit(target,all);
  if(after.ready()!=109||after.extras()!=0)throw new IOException("Verificação final incompleta.");
  System.out.println("\nSUCESSO: 109 de 109 arquivos verificados. Nenhuma pendência.");
  System.out.println("Abra o launcher, selecione o perfil confirmado e jogue. IP: "+IP);
  return 0;
 }
 static void runTerminal(String[] args){
  try{int code=terminal(args);if(code!=0)System.exit(code);}
  catch(Exception error){System.err.println("\nInstalação não concluída: "+error.getMessage());System.err.println("Corrija a pendência e execute novamente. Os arquivos válidos ficam no cache.");System.exit(1);}
 }
 public static void main(String[] args)throws Exception{
  if(args.length>0&&args[0].equals("--self-test")){
   if(entries().size()!=109||!mergeOptions("renderDistance:12\nkey_a:x\n","key_a:y\n","renderDistance:8\n").equals("renderDistance:12\nkey_a:y\n")||!asMap(new Json("{\"ok\":[1,true,\"test\"]}").parse()).containsKey("ok"))throw new Exception("Self-test failed");
   System.out.println("OK: manifesto, opções e JSON; "+resource("configs.txt").lines().count()+" configs.");return;
  }
  if(args.length==3&&args[0].equals("--test-backup")){
   Path target=validateTarget(Path.of(args[1]));if(Files.exists(target))throw new IOException("Teste só aceita destino inexistente.");
   Files.createDirectories(target.resolve("mods"));Files.writeString(target.resolve("mods/old.jar"),"old");Files.createDirectories(target.resolve("saves"));Files.writeString(target.resolve("saves/world-marker"),"preserve");Files.writeString(target.resolve("options.txt"),"renderDistance:12\nparticles:0\nmaxFps:120\n");Files.createDirectories(target.resolve("config/xaero/minimap/profiles"));Files.writeString(target.resolve("config/xaero/minimap/profiles/default.cfg"),"display_radar = true\ncustom = 123\n");
   install(target,Path.of(args[2]),entries(),System.out::println,n->{});
   try(var backups=Files.list(target)){Path backup=backups.filter(x->x.getFileName().toString().startsWith(".resenha-backup-")).findFirst().orElseThrow();if(!Files.readString(backup.resolve("mods/old.jar")).equals("old")||!Files.readString(target.resolve("saves/world-marker")).equals("preserve")||!Files.readString(target.resolve("options.txt")).contains("renderDistance:12"))throw new IOException("Backup or preservation test failed");if(!Files.readString(target.resolve("options.txt")).contains("particles:1")||!Files.readString(target.resolve("options.txt")).contains("maxFps:120")||!Files.readString(target.resolve("config/xaero/minimap/profiles/default.cfg")).contains("display_radar = false")||!Files.readString(target.resolve("config/xaero/minimap/profiles/default.cfg")).contains("custom = 123"))throw new IOException("Performance options test failed");}
   System.out.println("OK: backup, mundo preservado e preferencias existentes mantidas.");return;
  }
  if(args.length==2&&args[0].equals("--test-online")){
   Path target=validateTarget(Path.of(args[1]));if(Files.exists(target))throw new IOException("Teste exige destino inexistente.");
   install(target,null,entries(),System.out::println,n->{});
   if(audit(target,entries()).ready()!=109)throw new IOException("Verificação online incompleta.");
   System.out.println("PASS: instalação online integral, 109 arquivos com SHA-512 correto.");return;
  }
  if(args.length==3&&args[0].equals("--test-offline")){
   Path target=validateTarget(Path.of(args[1]));if(Files.exists(target))throw new IOException("Teste só aceita destino inexistente.");
   install(target,Path.of(args[2]),entries(),System.out::println,n->{});System.out.println("OK: instalação integral em pasta de teste.");return;
  }
  if(args.length==2&&args[0].equals("--screenshots")){UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());Path dir=Path.of(args[1]);Files.createDirectories(dir);SwingUtilities.invokeAndWait(()->{try{Screen v=new Screen(null,false);ProfileDiscovery.Profile sample=new ProfileDiscovery.Profile(Path.of("C:/Users/Jogador/AppData/Roaming/.minecraft/versions/ResenhaCraft"),"Perfil ResenhaCraft",null,"ResenhaCraft",false);v.refreshing=true;v.selector.addItem(sample);v.refreshing=false;v.select(sample);v.showAudit(new Audit(93,12,4,2,62000000L));snapshot(v.root,dir.resolve("installer-profile.png"));v.busy(true);v.status.setText("Baixando e verificando arquivos...");v.bar.setValue(64);v.log.setText("93 arquivos já corretos.\n12 arquivos faltando; 4 precisam de correção.\nBaixando da fonte oficial...\nVerificando SHA-512 antes de alterar o perfil.\n");snapshot(v.root,dir.resolve("installer-installing.png"));v.finished();snapshot(v.root,dir.resolve("installer-done.png"));}catch(Exception e){throw new RuntimeException(e);}});return;}
  if(args.length>0 || GraphicsEnvironment.isHeadless()){
   if(args.length==0)System.out.println("Ambiente sem interface gráfica detectado. Iniciando modo terminal.");
   runTerminal(args);return;
  }
  try{
   UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
   SwingUtilities.invokeAndWait(()->{JFrame f=new JFrame("Res3nhaCraft • Instalador");try{f.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);f.setIconImage(ImageIO.read(ResenhaInstaller.class.getResource("/icon.png")));Screen screen=new Screen(f,true);f.setContentPane(screen.root);f.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){if(!screen.working)f.dispose();else JOptionPane.showMessageDialog(f,"Aguarde a verificação/instalação terminar para fechar.");}});f.setMinimumSize(new Dimension(880,710));f.setSize(960,770);f.setLocationRelativeTo(null);f.setVisible(true);}catch(Exception e){f.dispose();throw new RuntimeException(e);}});
  }catch(Exception | LinkageError | AWTError e){
   System.err.println("Não foi possível abrir a interface gráfica. Iniciando modo terminal.");
   runTerminal(new String[]{"--terminal"});
  }
 }
}
