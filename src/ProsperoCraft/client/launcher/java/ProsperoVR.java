// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.regex.Pattern;

/** Add the bundled mod only to a dedicated instance. A failed preload leaves a retry marker. */
final class ProsperoVR {
 // Return true only when an explicit retry or a new guarded attempt may start.
 static boolean armPreload(Path game,boolean manual)throws java.io.IOException {
  Path marker=game.resolve(".psvr2-preloading");
  try { Files.createFile(marker); return true; }
  catch(java.nio.file.FileAlreadyExistsException previous){
   return manual && Files.isRegularFile(marker,java.nio.file.LinkOption.NOFOLLOW_LINKS) && Files.size(marker)==0;
  }
 }
 static void finishPreload(Path game)throws java.io.IOException {
  Files.deleteIfExists(game.resolve(".psvr2-preloading"));
 }
 static String prepare(String name,String version,String loader,Path game,Path bundled)throws Exception {
  if(!"PSVR2".equalsIgnoreCase(name)||!"26.3".equals(version)||!"fabric".equals(loader))
   return "OFF";
  if(!Files.isRegularFile(bundled))return "NOT_BUNDLED";
  Path mods=game.resolve("mods");
  if(Files.isDirectory(mods))try(var files=Files.list(mods)){
   for(Path file:files.filter(p->Files.isRegularFile(p)&&p.toString().endsWith(".jar")).toList()){
    if(ProsperoDependencies.providedIds(file).contains("vivecraft"))return "EXISTING_MOD";
   }
  }
  String path=bundled.toAbsolutePath().normalize().toString();
  String existing=System.getProperty("fabric.addMods","");
  if(!Arrays.asList(existing.split(Pattern.quote(File.pathSeparator))).contains(path))
   System.setProperty("fabric.addMods",existing.isEmpty()?path:existing+File.pathSeparator+path);
  // Keep the virtual gamepad mouse and its dependent keyboard mixin out of this instance.
  String key="fabric.debug.disableModIds";
  var disabled=new java.util.LinkedHashSet<>(Arrays.asList(System.getProperty(key,"").split(",")));
  disabled.remove("");
  disabled.add("controlify");
  disabled.add("prosperocraft_controlify_keyboard");
  System.setProperty(key,String.join(",",disabled));
  System.setProperty("prosperocraft.psvr2","true");
  return "BUNDLED";
 }
}
