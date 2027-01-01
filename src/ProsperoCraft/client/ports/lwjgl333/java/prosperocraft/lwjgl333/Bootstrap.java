/* SPDX-License-Identifier: GPL-3.0-or-later */
package prosperocraft.lwjgl333;

import org.lwjgl.Version;
import org.lwjgl.system.*;
import org.lwjgl.glfw.GLFW;

/** Entirely owned by the matched333 game loader. No game class or callback hook. */
public final class Bootstrap {
 private static boolean configured;
 private static native int nativeInterfaceSize();
 private static native int nativeGetVersion();
 private static native void beginShutdown();
 // ModLauncher's union: URLs hide the core JAR manifest from LWJGL 3.3.3.
 // For the NeoForge module read the original verified metadata directly.
 private static boolean matchedBuild(){
  String version=Version.getVersion();
  if("3.3.3+5".equals(version))return true;
  if(!"3.3.3-snapshot".equals(version)||!"mcvr.bindings".equals(Bootstrap.class.getModule().getName())
     ||Version.class.getModule()!=Bootstrap.class.getModule())return false;
  try(var stream=Bootstrap.class.getResourceAsStream("lwjgl-core.mf")){
   if(stream==null)return false;
   var attrs=new java.util.jar.Manifest(stream).getMainAttributes();
   return "lwjgl".equals(attrs.getValue("Implementation-Title"))&&"3.3.3".equals(attrs.getValue("Specification-Version"))
     &&"build 5".equals(attrs.getValue("Implementation-Version"));
  }catch(java.io.IOException e){throw new LinkageError("Cannot read LWJGL metadata",e);}
 }
 public static synchronized void configure(){
  if(configured)return;
  if(Platform.get()!=Platform.PS5||!matchedBuild())throw new LinkageError("Matched truthful PS5 LWJGL333 owner required");
  Configuration.MEMORY_ALLOCATOR.set("system");
  Configuration.LIBRARY_NAME.set("lwjgl333");
  Configuration.GLFW_LIBRARY_NAME.set("ps5glfw");
  Configuration.OPENAL_LIBRARY_NAME.set("ps5openal");
  Library.initialize();
  RuntimeAbi.validate(System.getProperty("java.specification.version"), nativeGetVersion(), nativeInterfaceSize());
  // Separate group owns only its own native thread attachment/destructor state.
  Runtime.getRuntime().addShutdownHook(new Thread(Bootstrap::beginShutdown,"LWJGL333 native shutdown"));
  System.setProperty("ps5.opengl.provider","zink");
  GLFW.glfwInitHint(GLFW.GLFW_PLATFORM,GLFW.GLFW_PLATFORM_NULL);
  configured=true;
 }
 private Bootstrap(){}
}
