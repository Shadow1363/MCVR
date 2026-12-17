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
   var lib=new ProsperoLibrary(root);
   var vr=lib.add("Approved","26.3",32,"fabric",true);
   var app=new ProsperoLauncher(null,root,null);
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
