import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;
import java.util.stream.*;
import static java.nio.file.StandardCopyOption.*;

final class ProfileDiscovery {
 record Profile(Path dir,String label,Path root,String version,boolean create) {
  public String toString(){return label+" — "+dir.getFileName();}
 }
 static final String MC=ResenhaInstaller.MC, NEO=ResenhaInstaller.LOADER;
 static Map<?,?> read(Path p){try{return ResenhaInstaller.asMap(new ResenhaInstaller.Json(Files.readString(p)).parse());}catch(Exception e){return Map.of();}}
 static String str(Object v){return v instanceof String s?s:"";}
 static Path path(String s){try{return s.isBlank()?null:Path.of(s).toAbsolutePath().normalize();}catch(Exception e){return null;}}
 static boolean named(String s){return s.toLowerCase(Locale.ROOT).replace("3","e").contains("resenhacraft");}
 static List<String> args(Object o){
  List<String> a=new ArrayList<>();if(o instanceof List<?> list)for(Object v:list){
   if(v instanceof String s)a.add(s);else if(v instanceof Map<?,?> m){Object x=m.containsKey("values")?m.get("values"):m.get("value");if(x instanceof String s)a.add(s);else if(x instanceof List<?> l)for(Object z:l)if(z instanceof String s)a.add(s);}
  }return a;
 }
 static boolean flag(List<String> a,String k,String v){for(int i=0;i+1<a.size();i++)if(a.get(i).equals(k)&&a.get(i+1).equals(v))return true;return false;}
 static boolean exact(Path json){
  Map<?,?> d=read(json);List<String> a=args(ResenhaInstaller.asMap(d.get("arguments")).get("game"));
  boolean neo=flag(a,"--fml.neoForgeVersion",NEO);
  if(!neo && d.get("libraries") instanceof List<?> ls)neo=ls.stream().anyMatch(x->str(ResenhaInstaller.asMap(x).get("name")).matches("net\\.neoforged:neoforge:"+NEO.replace(".","\\.")+"(?::.*)?"));
  boolean mc=flag(a,"--fml.mcVersion",MC)||MC.equals(d.get("inheritsFrom"));
  return mc&&neo;
 }
 static boolean prism(Path instance){
  Object c=read(instance.resolve("mmc-pack.json")).get("components");if(!(c instanceof List<?> ls))return false;
  boolean mc=false,neo=false;for(Object x:ls){Map<?,?> m=ResenhaInstaller.asMap(x);if("net.minecraft".equals(m.get("uid"))&&MC.equals(m.get("version")))mc=true;if("net.neoforged".equals(m.get("uid"))&&NEO.equals(m.get("version")))neo=true;}return mc&&neo;
 }
 static boolean modrinth(Path dir){
  Map<?,?> m=read(dir.resolve("profile.json"));if(m.isEmpty())return false;
  Map<?,?> nested=ResenhaInstaller.asMap(m.get("metadata"));if(!nested.isEmpty())m=nested;
  return MC.equals(m.get("game_version"))&&"neoforge".equalsIgnoreCase(str(m.get("loader")))&&(NEO.equals(m.get("loader_version"))||NEO.equals(ResenhaInstaller.asMap(m.get("loader_version")).get("id")));
 }
 static List<Path> children(Path dir){if(!Files.isDirectory(dir))return List.of();try(var s=Files.list(dir)){return s.filter(Files::isDirectory).sorted().toList();}catch(Exception e){return List.of();}}
 static List<Path> roots(Path home,Map<String,String> env){
  LinkedHashSet<Path> r=new LinkedHashSet<>();Path app=path(env.getOrDefault("APPDATA",""));if(app!=null)r.add(app.resolve(".minecraft"));
  r.add(home.resolve(".minecraft"));r.add(home.resolve(".var/app/com.mojang.Minecraft/.minecraft"));r.add(home.resolve("snap/minecraft-launcher/current/.minecraft"));
  return new ArrayList<>(r);
 }
 static List<Path> instanceRoots(Path home,Map<String,String> env){
  LinkedHashSet<Path> r=new LinkedHashSet<>();Path app=path(env.getOrDefault("APPDATA","")),xdg=path(env.getOrDefault("XDG_DATA_HOME",""));if(xdg==null)xdg=home.resolve(".local/share");
  for(Path base:Arrays.asList(app,xdg,home.resolve(".var/app/org.prismlauncher.PrismLauncher/data"),home.resolve(".var/app/com.modrinth.ModrinthApp/data"))){if(base==null)continue;
   for(String rel:List.of("PrismLauncher/instances","MultiMC/instances","ModrinthApp/profiles","com.modrinth.theseus/profiles","theseus/profiles"))r.add(base.resolve(rel));
  }return new ArrayList<>(r);
 }
 static List<Profile> discover(Path home,Map<String,String> env){
  Map<Path,Profile> found=new LinkedHashMap<>();
  for(Path root:roots(home,env)){
   Path versions=root.resolve("versions");List<Path> v=children(versions).stream().filter(p->exact(p.resolve(p.getFileName()+".json"))).toList();
   for(Path p:v){if(named(p.getFileName().toString()))add(found,new Profile(p,"Perfil ResenhaCraft",root,p.getFileName().toString(),false));}
   Path launcher=root.resolve("launcher_profiles.json");Map<?,?> d=read(launcher);
   for(Object raw:ResenhaInstaller.asMap(d.get("profiles")).values()){
    Map<?,?> m=ResenhaInstaller.asMap(raw);String id=str(m.get("lastVersionId"));if(id.isEmpty()||!v.stream().anyMatch(p->p.getFileName().toString().equals(id)))continue;
    Path game=path(str(m.get("gameDir")));if(game==null||game.equals(root)||!Files.isDirectory(game))continue;
    add(found,new Profile(game,"Minecraft Launcher: "+str(m.get("name")),root,id,false));
   }
   if(!v.isEmpty()&&Files.isRegularFile(launcher)&&!d.isEmpty()){
    String id=v.stream().map(p->p.getFileName().toString()).filter(s->!named(s)).findFirst().orElse(v.get(0).getFileName().toString());
    Path game=root.resolve("ResenhaCraft");if(!found.containsKey(game)&&(!Files.exists(game)||Files.isDirectory(game)))add(found,new Profile(game,"Criar perfil ResenhaCraft (Minecraft Launcher)",root,id,true));
   }
  }
  for(Path root:instanceRoots(home,env))for(Path instance:children(root)){
   if(prism(instance)){Path p=Files.isDirectory(instance.resolve(".minecraft"))?instance.resolve(".minecraft"):instance.resolve("minecraft");if(Files.isDirectory(p))add(found,new Profile(p,"Prism / MultiMC: "+instance.getFileName(),null,"",false));}
   else if(modrinth(instance))add(found,new Profile(instance,"Modrinth App: "+instance.getFileName(),null,"",false));
  }
  return found.values().stream().sorted(Comparator.comparingInt(p->p.create?3:named(p.dir.toString())||named(p.label)?0:1)).toList();
 }
 static void add(Map<Path,Profile> m,Profile p){m.putIfAbsent(p.dir.toAbsolutePath().normalize(),p);}
 static Profile manual(Path p,List<Profile> candidates){
  p=p.toAbsolutePath().normalize();for(Profile x:candidates)if(x.dir.equals(p))return x;
  if(p.getFileName()!=null&&p.getFileName().toString().equalsIgnoreCase("mods"))p=p.getParent();
  for(Profile x:candidates)if(x.dir.equals(p))return x;
  if(p.getParent()!=null&&prism(p.getParent())&&(p.getFileName().toString().equals(".minecraft")||p.getFileName().toString().equals("minecraft")))return new Profile(p,"Prism / MultiMC",null,"",false);
  if(prism(p)){for(String n:List.of(".minecraft","minecraft"))if(Files.isDirectory(p.resolve(n)))return new Profile(p.resolve(n),"Prism / MultiMC",null,"",false);}
  if(modrinth(p))return new Profile(p,"Modrinth App",null,"",false);
  if(p.getFileName()!=null&&exact(p.resolve(p.getFileName()+".json")))return new Profile(p,"Perfil NeoForge confirmado",null,"",false);
  return null;
 }
 static String normalizeProfile(Path p){return p.toAbsolutePath().normalize().toString();}
 static String json(Object x){
  if(x==null)return "null";if(x instanceof Boolean||x instanceof Number)return x.toString();
  if(x instanceof Map<?,?> m)return "{"+String.join(",",m.entrySet().stream().map(e->json(e.getKey().toString())+":"+json(e.getValue())).toList())+"}";
  if(x instanceof List<?> l)return "["+String.join(",",l.stream().map(ProfileDiscovery::json).toList())+"]";
  String s=x.toString();StringBuilder b=new StringBuilder("\"");for(char c:s.toCharArray())switch(c){case '"'->b.append("\\\"");case '\\'->b.append("\\\\");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");default->{if(c<32)b.append(String.format("\\u%04x",(int)c));else b.append(c);}}return b.append('"').toString();
 }
 @SuppressWarnings("unchecked") static void create(Profile p)throws IOException{
  if(!p.create)return;if(!exact(p.root.resolve("versions").resolve(p.version).resolve(p.version+".json")))throw new IOException("A versão NeoForge deixou de existir.");
  Path file=p.root.resolve("launcher_profiles.json");Map<String,Object> d=(Map<String,Object>)read(file);if(d.isEmpty()||!(d.get("profiles") instanceof Map<?,?>))throw new IOException("O arquivo de perfis do launcher mudou. Abra o launcher para criar o perfil.");
  Map<String,Object> profiles=(Map<String,Object>)d.get("profiles");String name="resenhacraft-"+UUID.randomUUID();
  profiles.put(name,new LinkedHashMap<>(Map.of("name","ResenhaCraft","type","custom","lastVersionId",p.version,"gameDir",p.dir.toString(),"icon","Grass","created",java.time.Instant.now().toString(),"lastUsed",java.time.Instant.now().toString())));
  Path backup=file.resolveSibling("launcher_profiles.resenha-backup-"+System.currentTimeMillis()+".json"),tmp=Files.createTempFile(p.root,".resenha-profiles-",".tmp");
  Files.copy(file,backup);Files.writeString(tmp,json(d),StandardCharsets.UTF_8);
  try{Files.move(tmp,file,ATOMIC_MOVE,REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,REPLACE_EXISTING);}
 }
}
