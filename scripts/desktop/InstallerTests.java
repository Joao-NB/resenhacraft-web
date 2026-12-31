import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import javax.swing.*;
final class InstallerTests {
 static void check(boolean x,String msg){if(!x)throw new AssertionError(msg);}
 static final String VALID="{\"id\":\"ResenhaCraft\",\"arguments\":{\"game\":[{\"values\":[\"--fml.neoForgeVersion\"]},{\"values\":[\"21.1.269\"]},{\"values\":[\"--fml.mcVersion\"]},{\"values\":[\"1.21.1\"]}]}}";
 static void write(Path path,String content)throws Exception{Files.createDirectories(path.getParent());Files.writeString(path,content);}
 static void detection(Path base)throws Exception{
  Path windows=base.resolve("Windows/AppData/Roaming"),linux=base.resolve("Linux"),xdg=linux.resolve("xdg"),w=windows.resolve(".minecraft");
  Path target=w.resolve("versions/ResenhaCraft");write(target.resolve("ResenhaCraft.json"),VALID);
  write(w.resolve("versions/Decoy/Decoy.json"),"{\"comment\":\"21.1.269 1.21.1\"}");
  var windowsProfiles=ProfileDiscovery.discover(base.resolve("Windows"),Map.of("APPDATA",windows.toString()));
  check(windowsProfiles.size()==1&&windowsProfiles.get(0).dir().equals(target),"Windows TLauncher detection");
  check(!ProfileDiscovery.exact(w.resolve("versions/Decoy/Decoy.json")),"false positive");
  Path mc=linux.resolve(".minecraft");write(mc.resolve("versions/neoforge-21.1.269/neoforge-21.1.269.json"),VALID.replace("ResenhaCraft","neoforge-21.1.269"));
  write(mc.resolve("launcher_profiles.json"),"{\"profiles\":{},\"settings\":{\"keep\":true},\"number\":123}");
  Path prism=xdg.resolve("PrismLauncher/instances/Aventura");
  write(prism.resolve("mmc-pack.json"),"{\"components\":[{\"uid\":\"net.minecraft\",\"version\":\"1.21.1\"},{\"uid\":\"net.neoforged\",\"version\":\"21.1.269\"}]}");
  Files.createDirectories(prism.resolve(".minecraft"));
  Path wrong=xdg.resolve("PrismLauncher/instances/Errado");
  write(wrong.resolve("mmc-pack.json"),"{\"components\":[{\"uid\":\"net.minecraft\",\"version\":\"1.21.1\"},{\"uid\":\"net.neoforged\",\"version\":\"21.1.270\"}]}");Files.createDirectories(wrong.resolve(".minecraft"));
  var linuxProfiles=ProfileDiscovery.discover(linux,Map.of("XDG_DATA_HOME",xdg.toString()));
  check(linuxProfiles.size()==2,"Linux XDG and official launcher detection: "+linuxProfiles);
  check(linuxProfiles.stream().anyMatch(p->p.dir().equals(prism.resolve(".minecraft"))),"Prism detection");
  var created=linuxProfiles.stream().filter(ProfileDiscovery.Profile::create).findFirst().orElseThrow();
  ProfileDiscovery.create(created);check(Files.readString(mc.resolve("launcher_profiles.json")).contains("\"keep\":true"),"profile settings preserved");
  check(Files.readString(mc.resolve("launcher_profiles.json")).contains(created.version()),"created profile version");
  check(ProfileDiscovery.manual(wrong.resolve(".minecraft"),linuxProfiles)==null,"wrong profile rejected");
  System.out.println("PASS: Windows/TLauncher, Linux XDG/Prism, NeoForge exact, official isolated profile, invalid profile rejected.");
 }
 public static void main(String[] a)throws Exception{
  if(a.length==2&&a[0].equals("--detect-only")){detection(Path.of(a[1]).toAbsolutePath());return;}
  Path base=Path.of(a[0]).toAbsolutePath(),zip=Path.of(a[1]).toAbsolutePath(),shots=Path.of(a[2]).toAbsolutePath();Files.createDirectories(base);Files.createDirectories(shots);
  detection(base.resolve("detection"));Path game=base.resolve("ResenhaCraft-test");check(!Files.exists(game),"test target must be new");
  var all=ResenhaInstaller.entries();var first=all.get(0);var second=all.get(1);Files.createDirectories(game.resolve("mods"));
  try(ZipFile z=new ZipFile(zip.toFile());InputStream in=z.getInputStream(z.getEntry(first.rel()))){Files.copy(in,game.resolve(first.rel()));}
  write(game.resolve(second.rel()),"corrupt");write(game.resolve("mods/old.jar"),"extra");write(game.resolve("saves/world-marker"),"preserve");write(game.resolve("options.txt"),"renderDistance:12\nparticles:0\nmaxFps:120\n");
  ResenhaInstaller.Audit before=ResenhaInstaller.audit(game,all);check(before.ready()==1&&before.repair()==1&&before.missing()==107&&before.extras()==1,"audit incomplete");
  SwingUtilities.invokeAndWait(()->{});final ResenhaInstaller.Screen[] screen=new ResenhaInstaller.Screen[1];
  SwingUtilities.invokeAndWait(()->{try{
   var s=new ResenhaInstaller.Screen(null,false);var profile=new ProfileDiscovery.Profile(Path.of("C:/Users/Jogador/AppData/Roaming/.minecraft/versions/ResenhaCraft"),"Perfil ResenhaCraft (teste)",null,"ResenhaCraft",false);s.refreshing=true;s.selector.addItem(profile);s.refreshing=false;s.select(profile);s.showAudit(before);screen[0]=s;
   ResenhaInstaller.snapshot(s.root,shots.resolve("installer-profile.png"));s.busy(true);s.log.setText("");s.status.setText("Preparando os arquivos...");
  }catch(Exception e){throw new RuntimeException(e);}});
  boolean[] captured={false};ResenhaInstaller.install(game,zip,all,msg->{System.out.println(msg);try{SwingUtilities.invokeAndWait(()->screen[0].log.append(msg+"\n"));}catch(Exception e){throw new RuntimeException(e);}},n->{if(n>=58&&!captured[0]&&n<100){captured[0]=true;try{SwingUtilities.invokeAndWait(()->{screen[0].bar.setValue(n);screen[0].status.setText("Verificando arquivos antes da instalação...");try{ResenhaInstaller.snapshot(screen[0].root,shots.resolve("installer-installing.png"));}catch(IOException e){throw new UncheckedIOException(e);}});}catch(Exception e){throw new RuntimeException(e);}}});
  check(ResenhaInstaller.audit(game,all).ready()==109,"integral verification");check(Files.readString(game.resolve("saves/world-marker")).equals("preserve"),"save lost");check(Files.readString(game.resolve("options.txt")).contains("renderDistance:12"),"distance lost");check(Files.readString(game.resolve("options.txt")).contains("particles:1"),"optimization absent");
  try(var files=Files.list(game)){Path backup=files.filter(p->p.getFileName().toString().startsWith(".resenha-backup-")).findFirst().orElseThrow();check(Files.readString(backup.resolve("mods/old.jar")).equals("extra"),"backup missing");}
  SwingUtilities.invokeAndWait(()->{screen[0].finished();try{ResenhaInstaller.snapshot(screen[0].root,shots.resolve("installer-done.png"));}catch(IOException e){throw new UncheckedIOException(e);}});
  ResenhaInstaller.install(game,null,all,System.out::println,n->{});check(ResenhaInstaller.audit(game,all).ready()==109,"repeat install failed");
  System.out.println("PASS: 109 verified; absent/corrupt files detected; extra backed up; save and distance preserved; reinstall without ZIP/network.");
 }
}
