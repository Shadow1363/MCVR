import java.nio.file.*;
import java.io.File;

public class LauncherTest {
 public static void main(String[] args)throws Exception {
  Path game=Files.createTempDirectory("vr-launch").toRealPath();
  Path jar=Path.of(args[0]).toAbsolutePath();
  Path mods=Files.createDirectory(game.resolve("mods"));
  Path installed=mods.resolve("renamed.jar");
  try {
   assert ProsperoVR.armPreload(game,false);
   assert !ProsperoVR.armPreload(game,false);
   assert ProsperoVR.armPreload(game,true);
   ProsperoVR.finishPreload(game);
   assert ProsperoVR.armPreload(game,false);
   ProsperoVR.finishPreload(game);
   assert "OFF".equals(ProsperoVR.prepare("Survival","26.3","fabric",game,jar));
   assert "OFF".equals(ProsperoVR.prepare("PSVR2","26.2","fabric",game,jar));
   assert "OFF".equals(ProsperoVR.prepare("PSVR2","26.3","vanilla",game,jar));
   assert "NOT_BUNDLED".equals(ProsperoVR.prepare("PSVR2","26.3","fabric",game,installed));
   Files.copy(jar,installed);
   assert "EXISTING_MOD".equals(ProsperoVR.prepare("PSVR2","26.3","fabric",game,jar));
   assert System.getProperty("prosperocraft.psvr2")==null;
   assert System.getProperty("fabric.debug.disableModIds")==null;
   System.setProperty("fabric.debug.disableModIds","keep");
   Files.delete(installed);
   System.setProperty("fabric.addMods","controlify-keyboard.jar");
   for(int i=0;i<2;i++)
    assert "BUNDLED".equals(ProsperoVR.prepare("psvr2","26.3","fabric",game,jar));
   assert System.getProperty("fabric.addMods").equals("controlify-keyboard.jar"+File.pathSeparator+jar);
   assert Boolean.getBoolean("prosperocraft.psvr2");
   assert System.getProperty("fabric.debug.disableModIds").equals("keep,controlify,prosperocraft_controlify_keyboard");
   System.out.println("VR instance selection, duplicate detection and mod path checks passed");
  } finally {
   Files.deleteIfExists(installed);Files.delete(mods);Files.delete(game);
  }
 }
}
