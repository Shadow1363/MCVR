// SPDX-License-Identifier: GPL-3.0-or-later
package mcvr;
import cpw.mods.modlauncher.serviceapi.ILaunchPluginService;
import java.util.EnumSet;
import org.objectweb.asm.Type;

/** Initialize the native bindings in the same module that Minecraft uses. */
public final class NeoBindings implements ILaunchPluginService {
 public NeoBindings(){
  System.out.println("MCVR NeoForge 1.21.1 initializing PS5 bindings");
  prosperocraft.lwjgl333.Bootstrap.configure();
  System.out.println("MCVR NeoForge PS5 bindings ready");
 }
 public String name(){return "mcvr_ps5_bindings";}
 public EnumSet<Phase> handlesClass(Type type,boolean empty){return EnumSet.noneOf(Phase.class);}
}
