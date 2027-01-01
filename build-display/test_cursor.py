from pathlib import Path
import tempfile,subprocess,zipfile
with tempfile.TemporaryDirectory() as d:
 def stub(name,body):
  p=Path(d,name.replace('.','/')+'.java')
  p.parent.mkdir(exist_ok=True,parents=True)
  package,_,cls=name.rpartition('.')
  p.write_text(('package '+package+';' if package else '')+'public class '+cls+'{'+body+'}')
 stub('net.minecraft.client.gui.screens.Screen','')
 stub('net.minecraft.client.gui.Gui','public screensDummy ignore; class screensDummy{} public net.minecraft.client.gui.screens.Screen value=new net.minecraft.client.gui.screens.Screen();public net.minecraft.client.gui.screens.Screen screen(){return value;}')
 stub('com.mojang.blaze3d.platform.Window','public int getScreenWidth(){return 1920;}public int getScreenHeight(){return 1080;}')
 stub('net.minecraft.client.Minecraft','public net.minecraft.client.gui.Gui gui=new net.minecraft.client.gui.Gui();static Minecraft instance=new Minecraft();public static Minecraft getInstance(){return instance;} public boolean isWindowActive(){return true;}public com.mojang.blaze3d.platform.Window getWindow(){return new com.mojang.blaze3d.platform.Window();}')
 stub('org.lwjgl.sdl.SDLHints','public static String current="1"; public static String SDL_GetHint(CharSequence k){return current;}public static boolean SDL_SetHint(CharSequence k,CharSequence v){current=v.toString();return true;}')
 stub('org.vivecraft.client_vr.provider.InputSimulator','public static int clicks, releases, backs; public static void pressMouse(int n){clicks++;}public static void releaseMouse(int n){releases++;}public static void pressKey(int n){backs++;}public static void releaseKey(int n){} public static void setMousePos(double x,double y){assert x>=0&&x<1920&&y>=0&&y<1080;}')
 stub('ClientStartup25','''
 static int b,mask=3;static boolean shown;
 public static int psvr2(int op,float[] in,java.nio.ByteBuffer a,java.nio.ByteBuffer c,java.nio.ByteBuffer d){
 if(op==8){in[0]=.5f;in[1]=0;in[2]=b;return mask;}
 assert op==9;shown=in[0]==1;return 0;
 }
 static void tick(int down,boolean vr){b=down;org.vivecraft.client_vr.provider.psvr2.SenseCursor.tick(vr,true);}
 public static void main(String[] args){
 tick(1,false);assert shown&&INPUT.clicks==0;
 tick(0,false);tick(1,false);tick(1,false);assert INPUT.clicks==1;
 tick(1,true);assert INPUT.releases==1&&!shown&&org.lwjgl.sdl.SDLHints.current.equals("0");
 tick(1,false);assert INPUT.clicks==1;
 tick(0,false);tick(2,false);tick(2,false);assert INPUT.backs==1;
 tick(0,false);tick(1,false);mask=0;tick(1,false);
 assert !shown&&INPUT.releases==2&&org.lwjgl.sdl.SDLHints.current.equals("1");
 System.out.println("PASS packaged cursor handoff, held inputs, back and disconnect");
 }'''.replace('INPUT','org.vivecraft.client_vr.provider.InputSimulator'))
 with zipfile.ZipFile('build-display/candidate121/PPSA73642.zip') as package:
  import io
  with zipfile.ZipFile(io.BytesIO(package.read('PPSA73642/assets/java25/ports/vivecraft-psvr2.jar'))) as mod:
   mod.extract('org/vivecraft/client_vr/provider/psvr2/SenseCursor.class',d)
 subprocess.run(['javac','-cp',d,'-d',d,*map(str,Path(d).rglob('*.java'))],check=True)
 subprocess.run(['java','-ea','-cp',d,'ClientStartup25'],check=True)
