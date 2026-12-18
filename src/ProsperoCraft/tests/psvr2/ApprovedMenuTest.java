import java.nio.file.*;
import java.util.Comparator;

public class ApprovedMenuTest {
 static void set(ProsperoLauncher app,String name,Object value)throws Exception{
  var field=ProsperoLauncher.class.getDeclaredField(name);
  field.setAccessible(true);field.set(app,value);
 }
 static String[] waitIdle(ProsperoLauncher app)throws Exception {
  for(int i=0;i<300;i++){
   var f=app.tick(0);
   if(!"BUSY".equals(f[64]))return f;
   Thread.sleep(10);
  }
  throw new AssertionError("menu busy");
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("mcvr-approved").toRealPath();
  try{
   var reader=new ProsperoLauncher(null,root,null);
   assert reader.checkLossless(root).contains("Missing app folder");
   Path folder=Files.createDirectory(root.resolve("lossless"));
   Path file=Files.createFile(folder.resolve("lossless.dll"));
   assert reader.checkLossless(root).contains("Missing or empty");
   Files.writeString(file,"fixture");
   assert reader.checkLossless(root).isEmpty();
   try(var arena=java.lang.foreign.Arena.ofConfined()){
    Path chosen=ProsperoLauncher.findLossless(root);
    assert chosen.equals(file);
    var data=ProsperoLauncher.readLossless(chosen,arena);
    assert data.isDirect()&&data.remaining()==7&&data.capacity()==7;
    assert java.nio.charset.StandardCharsets.UTF_8.decode(data).toString().equals("fixture");
   }
   assert ProsperoLauncher.losslessResult(0).contains("Passed 4");
   for(int i=-1;i>=-10;--i)assert !ProsperoLauncher.losslessResult(i).contains("Passed");
   Files.delete(file);
   Files.createSymbolicLink(file,Files.writeString(root.resolve("other"),"fixture"));
   assert reader.checkLossless(root).contains("Missing or empty");
   Files.delete(file);
   var lib=new ProsperoLibrary(root);
   var vr=lib.add("Approved","26.3",32,"fabric",true);
   var app=new ProsperoLauncher(null,root,null);
   var settings=new ProsperoLauncher(null,root,null);
   set(settings,"page",2);set(settings,"row",12);
   String[] check=settings.tick(0);
   assert check[83].equals("14")&&check[84].equals("7")&&check[87].contains("Offscreen");
   assert !settings.tick(0x4000)[87].equals(check[87]);
   set(settings,"row",13);
   assert settings.tick(0)[88].equals("PS VR2");
   assert settings.tick(0x4000)[88].equals("Quest");
   assert settings.tick(0x4000)[88].equals("PS VR2");
   set(app,"detail",vr);set(app,"page",12);set(app,"row",3);
   assert app.tick(0)[95].equals("Approved");
   app.tick(0x20);app.tick(0x4000);
   var f=waitIdle(app);
   assert f[103].equals("APPROVED")&&f[83].equals("3"):f[103]+" "+f[2];
   assert f[111].equals("[ ] Sodium")&&f[92].equals("Apply VR preset");
   app.tick(0x20);app.tick(0x4000);
   assert waitIdle(app)[103].equals("INSTALLED");
   int click=(1<<28)|(12<<20)|(3<<16)|0x8000;
   app.tick(click|16);
   assert waitIdle(app)[103].equals("APPROVED");
   assert app.tick(click)[92].equals("Confirm VR preset");
   assert app.tick(0x20)[92].equals("Apply VR preset");
   app.tick(click|4);
   assert app.tick(0)[111].equals("[X] Sodium");
   System.out.println("PASS Browse / Approved / Installed, controller and pointer, queue and confirmation");
  }finally{
   try(var paths=Files.walk(root)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}
  }
 }
}
