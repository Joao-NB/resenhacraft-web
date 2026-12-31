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
 static final String VERSION="2.0.2", MC="1.21.1", LOADER="21.1.269", IP="res3nhacraft.mcsh.gg";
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
 static Path minecraft(){String app=System.getenv("APPDATA");return app!=null&&!app.isBlank()?Path.of(app,".minecraft"):HOME.resolve(".minecraft");}
 static boolean exactJson(Path p){try{String s=Files.readString(p);return s.contains(LOADER)&&s.contains(MC);}catch(Exception e){return false;}}
 static boolean loaderInstalled(Path root){Path versions=root.resolve("versions");if(!Files.isDirectory(versions))return false;try(var s=Files.list(versions)){return s.anyMatch(p->exactJson(p.resolve(p.getFileName()+".json")));}catch(Exception e){return false;}}
 static Path detect(){
  Path mc=minecraft(), tl=mc.resolve("versions/ResenhaCraft");if(exactJson(tl.resolve("ResenhaCraft.json")))return tl;
  try{Object o=new Json(Files.readString(mc.resolve("launcher_profiles.json"))).parse();Map<?,?> m=asMap(asMap(o).get("profiles"));
   for(Object v:m.values()){Map<?,?> profile=asMap(v);String id=String.valueOf(profile.get("lastVersionId"));Object game=profile.get("gameDir");
    if(game instanceof String s && !s.isBlank() && (s.toLowerCase(Locale.ROOT).contains("resenhacraft")||s.toLowerCase(Locale.ROOT).contains("res3nhacraft")||String.valueOf(profile.get("name")).toLowerCase(Locale.ROOT).contains("resenha")) && exactJson(mc.resolve("versions").resolve(id).resolve(id+".json"))){Path p=Path.of(s).toAbsolutePath().normalize();if(!p.equals(mc))return p;}}
  }catch(Exception ignored){}
  return mc.resolve("ResenhaCraft");
 }
 static Path validateTarget(Path p)throws IOException{
  p=p.toAbsolutePath().normalize();Path mc=minecraft().toAbsolutePath().normalize();
  if(p.getParent()==null||p.equals(HOME)||p.equals(mc)||p.equals(mc.resolve("versions"))||p.equals(mc.resolve("libraries"))||p.equals(STORE)||p.startsWith(STORE)||p.getNameCount()<2)throw new IOException("Selecione a pasta exclusiva do perfil, nunca a .minecraft inteira.");
  // Existing arbitrary locations need a recognizable game directory or a dedicated ResenhaCraft folder.
  String n=p.getFileName().toString().toLowerCase(Locale.ROOT);
  boolean dedicated=n.contains("resenhacraft")||n.contains("res3nhacraft");
  if(!dedicated && !Files.isDirectory(p.resolve("mods")) && !Files.isRegularFile(p.resolve("options.txt")))throw new IOException("Escolha uma pasta de perfil existente ou uma pasta chamada ResenhaCraft.");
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
  try{
   String body="{\"algorithm\":\"sha512\",\"hashes\":["+String.join(",",need.stream().map(e->"\""+e.hash+"\"").toList())+"]}";
   HttpRequest req=HttpRequest.newBuilder(URI.create("https://api.modrinth.com/v2/version_files")).timeout(Duration.ofSeconds(45)).header("User-Agent","ResenhaCraft/2.0 installer (Joao-NB/resenhacraft-web)").header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
   var resp=HTTP.send(req,HttpResponse.BodyHandlers.ofString());if(resp.statusCode()!=200)throw new IOException("HTTP "+resp.statusCode());
   Map<?,?> result=asMap(new Json(resp.body()).parse());
   for(Entry e:need){Map<?,?> v=asMap(result.get(e.hash));if(v.get("files") instanceof List<?> fs)for(Object f:fs){Map<?,?> file=asMap(f);if(e.hash.equals(asMap(file.get("hashes")).get("sha512")) && file.get("url") instanceof String s&&allowed(URI.create(s)))urls.put(e.hash,s);}}
   log.accept("Fontes oficiais encontradas: "+urls.size()+" de "+list.size());
  }catch(Exception e){log.accept("Consulta online indisponível: "+e.getMessage());}return urls;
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
  Files.createDirectories(CACHE); List<Entry> missing=new ArrayList<>();int done=0;
  try(ZipFile zip=source!=null&&Files.isRegularFile(source)?new ZipFile(source.toFile()):null){
   for(Entry e:all){Path cached=CACHE.resolve(e.hash); if(!verified(cached,e)){
     Path existing=safe(target,e.rel());Path src=source!=null&&Files.isDirectory(source)?source.resolve(e.rel()):null;
     if(verified(existing,e))Files.copy(existing,cached,REPLACE_EXISTING);
     else if(src!=null&&verified(src,e))Files.copy(src,cached,REPLACE_EXISTING);
     else if(source!=null&&Files.isDirectory(source)&&verified(source.resolve(e.name),e))Files.copy(source.resolve(e.name),cached,REPLACE_EXISTING);
     else if(zip!=null){ZipEntry z=zip.getEntry(e.rel());if(z!=null&&!z.isDirectory()){try(InputStream in=zip.getInputStream(z)){copyLimited(in,cached,e.size);}catch(Exception ignored){}}}
    }
    if(!verified(cached,e))missing.add(e);else done++;
    progress.accept(done*80/all.size());
   }
  }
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
  for(String line:keys.split("\\R")){int k=line.indexOf(':');if(k>0)lines.put(line.substring(0,k),line);}
  return String.join("\n",other)+(other.isEmpty()?"":"\n")+String.join("\n",lines.values())+"\n";
 }
 static void install(Path input,Path src,List<Entry> all,Consumer<String> log,Consumer<Integer> progress)throws Exception{
  Path target=validateTarget(input);stage(target,src,all,log,progress);
  // Prepare all replacements before changing a single live file.
  Files.createDirectories(target);String stamp=Long.toString(System.currentTimeMillis());
  Path stage=safe(target,".resenha-stage-"+stamp),backup=safe(target,".resenha-backup-"+stamp);Files.createDirectories(stage);
  for(Entry e:all){Path p=safe(stage,e.rel());Files.createDirectories(p.getParent());Files.copy(CACHE.resolve(e.hash),p);if(!verified(p,e))throw new IOException("Falha de verificação de "+e.name);}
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
  List<String> changes=new ArrayList<>(List.of("mods","resourcepacks","options.txt"));changes.addAll(configs);
  List<String> backed=new ArrayList<>(),applied=new ArrayList<>();Files.createDirectories(backup);
  try{
   for(String rel:changes){Path live=safe(target,rel),fresh=safe(stage,rel),save=safe(backup,rel);
    if(Files.exists(live,LinkOption.NOFOLLOW_LINKS)){Files.createDirectories(save.getParent());Files.move(live,save);backed.add(rel);}
    Files.createDirectories(live.getParent());Files.move(fresh,live);applied.add(rel);
   }
   for(String retired:List.of("config/visuality","config/particular-common.toml","config/ambientsounds-client.json")){Path live=safe(target,retired);if(Files.exists(live,LinkOption.NOFOLLOW_LINKS)){Path save=safe(backup,retired);Files.createDirectories(save.getParent());Files.move(live,save);backed.add(retired);}}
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
 static JButton button(String s,boolean primary){JButton b=new JButton(s);b.setFont(new Font("SansSerif",Font.BOLD,13));b.setForeground(primary?BG:FG);b.setBackground(primary?GREEN:new Color(39,54,42));b.setFocusPainted(true);b.setBorder(new CompoundBorder(new LineBorder(primary?GOLD:LINE,2),new EmptyBorder(11,15,11,15)));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;}
 static void browse(String url){try{Desktop.getDesktop().browse(URI.create(url));}catch(Exception e){JOptionPane.showMessageDialog(null,url);}}
 static class Screen{
  final JPanel root=panel(new BorderLayout(0,0),BG);final JTextField target=new JTextField(detect().toString()),source=new JTextField("");final JTextArea log=new JTextArea(5,60);final JProgressBar bar=new JProgressBar(0,100);
  final JButton start=button("INSTALAR MODPACK",true),choose=button("Escolher pasta",false),local=button("Pasta ou ZIP",false),auto=button("Detectar perfil",false),clear=button("Limpar",false);
  final JLabel status=label("Pronto para preparar a aventura",14,GREEN,true),detected=label("",12,MUTED,false);
  final JFrame window;
  Screen(JFrame f)throws Exception{
   window=f;root.setBorder(new EmptyBorder(20,25,20,25));
   JPanel top=panel(new BorderLayout(18,0),BG);top.setBorder(new EmptyBorder(0,0,17,0));
   JLabel icon=new JLabel(new ImageIcon(ImageIO.read(ResenhaInstaller.class.getResource("/icon.png")).getScaledInstance(64,64,Image.SCALE_SMOOTH)));
   top.add(icon,BorderLayout.WEST);JPanel titles=panel(new GridLayout(3,1,0,0),BG);titles.add(label("RES3NHACRAFT",28,GOLD,true));titles.add(label("Prepare sua aventura",16,FG,true));titles.add(label("Minecraft Java 1.21.1  •  NeoForge 21.1.269  •  RPG 2.0.2",12,MUTED,false));top.add(titles,BorderLayout.CENTER);root.add(top,BorderLayout.NORTH);
   JPanel center=panel(new GridBagLayout(),PANEL);center.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(18,20,18,20)));root.add(center,BorderLayout.CENTER);
   GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(3,0,3,0);g.anchor=GridBagConstraints.NORTHWEST;
   center.add(label("01   Seu perfil de jogo",18,FG,true),g);g.gridy++;center.add(label("Use uma instalação separada. Mods e recursos antigos serão guardados.",12,MUTED,false),g);g.gridy++;
   JPanel t=panel(new BorderLayout(8,0),PANEL);styleField(target);t.add(target);JPanel actions=panel(new FlowLayout(FlowLayout.RIGHT,5,0),PANEL);actions.add(auto);actions.add(choose);t.add(actions,BorderLayout.EAST);center.add(t,g);g.gridy++;center.add(detected,g);
   g.gridy++;g.insets=new Insets(12,0,4,0);center.add(label("02   Origem dos arquivos",18,FG,true),g);g.gridy++;g.insets=new Insets(3,0,3,0);center.add(label("Baixe da fonte oficial ou selecione o pacote offline. 104 mods • 5 recursos. Vazio = download online.",12,MUTED,false),g);g.gridy++;
   JPanel s=panel(new BorderLayout(8,0),PANEL);styleField(source);source.setToolTipText("Vazio = downloads oficiais automáticos");s.add(source);JPanel srcBtns=panel(new FlowLayout(FlowLayout.RIGHT,5,0),PANEL);srcBtns.add(local);srcBtns.add(clear);s.add(srcBtns,BorderLayout.EAST);center.add(s,g);
   g.gridy++;g.insets=new Insets(12,0,4,0);center.add(label("03   Instalar com segurança",18,FG,true),g);g.gridy++;g.insets=new Insets(3,0,3,0);center.add(status,g);g.gridy++;
   bar.setForeground(GREEN);bar.setBackground(BG);bar.setStringPainted(true);bar.setBorder(new LineBorder(LINE));center.add(bar,g);g.gridy++;g.weighty=1;g.fill=GridBagConstraints.BOTH;
   log.setEditable(false);log.setBackground(BG);log.setForeground(MUTED);log.setFont(new Font("Monospaced",Font.PLAIN,12));log.setLineWrap(true);log.setWrapStyleWord(true);log.setText("• Seus mundos e contas não serão copiados ou apagados.\n• Os arquivos são verificados antes de alterar a instalação.\n");JScrollPane scroll=new JScrollPane(log);scroll.setBorder(new LineBorder(LINE));center.add(scroll,g);
   JPanel bottom=panel(new BorderLayout(7,0),BG);bottom.setBorder(new EmptyBorder(15,0,0,0));JPanel help=panel(new FlowLayout(FlowLayout.LEFT,6,0),BG);JButton loader=button("Obter NeoForge",false),ip=button("Copiar IP",false);help.add(loader);help.add(ip);bottom.add(help,BorderLayout.WEST);bottom.add(start,BorderLayout.EAST);root.add(bottom,BorderLayout.SOUTH);
   choose.addActionListener(e->pick(target,true));local.addActionListener(e->pick(source,false));clear.addActionListener(e->source.setText(""));auto.addActionListener(e->{target.setText(detect().toString());refresh();});
   target.addFocusListener(new FocusAdapter(){public void focusLost(FocusEvent e){refresh();}});
   loader.addActionListener(e->browse("https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.269/neoforge-21.1.269-installer.jar"));ip.addActionListener(e->{Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(IP),null);status.setText("IP copiado: "+IP);});start.addActionListener(e->run());refresh();
  }
  void styleField(JTextField f){f.setBackground(BG);f.setForeground(FG);f.setCaretColor(FG);f.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(9,9,9,9)));f.setFont(new Font("SansSerif",Font.PLAIN,13));}
  void refresh(){try{Path p=Path.of(target.getText());boolean exact=exactJson(p.resolve(p.getFileName()+".json"));detected.setText(exact?"Perfil NeoForge 21.1.269 identificado.":loaderInstalled(minecraft())?"NeoForge encontrado; confirme a pasta do perfil no launcher.":"NeoForge não confirmado. Instale 21.1.269 e use Java 21.");}catch(Exception e){detected.setText("Escolha a pasta do perfil.");}}
  void pick(JTextField f,boolean dirs){JFileChooser fc=new JFileChooser();fc.setFileSelectionMode(dirs?JFileChooser.DIRECTORIES_ONLY:JFileChooser.FILES_AND_DIRECTORIES);if(fc.showOpenDialog(window)==JFileChooser.APPROVE_OPTION){f.setText(fc.getSelectedFile().toString());refresh();}}
  void run(){
   try{
    Path p=validateTarget(Path.of(target.getText())),src=source.getText().isBlank()?null:Path.of(source.getText()).toAbsolutePath().normalize();if(src!=null&&!Files.exists(src))throw new IOException("Origem local não encontrada.");
    boolean exact=exactJson(p.resolve(p.getFileName()+".json"));
    String msg="Feche o Minecraft e o launcher antes de continuar.\n\nDestino: "+p+"\n\nA instalação substituirá mods e pacotes de recursos, aplicará configs e teclas do pack e criará backup. Mundos e outros arquivos serão preservados.";
    if(!exact)msg+="\n\nIMPORTANTE: não foi possível confirmar a versão desse perfil. Configure manualmente Minecraft 1.21.1 + NeoForge 21.1.269 com este diretório no launcher.";
    if(JOptionPane.showConfirmDialog(window,msg,"Confirmar instalação",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
    for(JComponent b:List.of(start,choose,local,auto,clear,target,source))b.setEnabled(false);log.setText("");status.setText("Verificando e preparando os arquivos...");
    new SwingWorker<Void,String>(){
     protected Void doInBackground()throws Exception{install(p,src,entries(),this::publish,this::setProgress);return null;}
     protected void process(List<String> chunks){for(String s:chunks)log.append(s+"\n");log.setCaretPosition(log.getDocument().getLength());}
     protected void done(){for(JComponent b:List.of(start,choose,local,auto,clear,target,source))b.setEnabled(true);try{get();status.setText("Instalado! Sua aventura pode começar.");bar.setValue(100);JOptionPane.showMessageDialog(window,"Instalação concluída.\nAbra o perfil NeoForge 21.1.269 no seu launcher.\nIP: "+IP);}catch(Exception e){Throwable x=e.getCause()!=null?e.getCause():e;status.setText("Instalação não concluída — veja o relatório.");log.append("\n"+x.getMessage()+"\n");JOptionPane.showMessageDialog(window,x.getMessage(),"Atenção",JOptionPane.WARNING_MESSAGE);}}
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
   if(c=='"')return str();int b=i;while(i<s.length()&&",]} \t\r\n".indexOf(s.charAt(i))<0)i++;String x=s.substring(b,i);if(x.equals("true"))return true;if(x.equals("false"))return false;if(x.equals("null"))return null;return Double.valueOf(x);
  }
  String str(){if(next()!='"')throw new IllegalArgumentException();i++;StringBuilder b=new StringBuilder();while(i<s.length()){char c=s.charAt(i++);if(c=='"')return b.toString();if(c=='\\'){c=s.charAt(i++);switch(c){case 'u':b.append((char)Integer.parseInt(s.substring(i,i+4),16));i+=4;break;case 'n':b.append('\n');break;case 'r':b.append('\r');break;case 't':b.append('\t');break;case 'b':b.append('\b');break;case 'f':b.append('\f');break;default:b.append(c);}}else b.append(c);}throw new IllegalArgumentException("JSON incompleto");}
 }
 static void layout(Component c){if(c instanceof Container x){x.doLayout();for(Component child:x.getComponents())layout(child);}}
 public static void main(String[] args)throws Exception{
  UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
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
  if(args.length==3&&args[0].equals("--test-offline")){
   Path target=validateTarget(Path.of(args[1]));if(Files.exists(target))throw new IOException("Teste só aceita destino inexistente.");
   install(target,Path.of(args[2]),entries(),System.out::println,n->{});System.out.println("OK: instalação integral em pasta de teste.");return;
  }
  if(args.length==2&&args[0].equals("--preview")){Screen v=new Screen(null);v.target.setText(".../.minecraft/versions/ResenhaCraft");v.detected.setText("Perfil NeoForge 21.1.269 identificado.");v.root.setSize(900,665);layout(v.root);BufferedImage image=new BufferedImage(900,665,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();v.root.printAll(g);g.dispose();ImageIO.write(image,"png",Path.of(args[1]).toFile());return;}
  SwingUtilities.invokeLater(()->{try{JFrame f=new JFrame("Res3nhaCraft • Instalador");f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);f.setIconImage(ImageIO.read(ResenhaInstaller.class.getResource("/icon.png")));f.setContentPane(new Screen(f).root);f.setMinimumSize(new Dimension(800,640));f.setSize(930,690);f.setLocationRelativeTo(null);f.setVisible(true);}catch(Exception e){JOptionPane.showMessageDialog(null,e.toString());}});
 }
}
