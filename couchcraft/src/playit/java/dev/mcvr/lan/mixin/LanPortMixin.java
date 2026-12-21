package dev.mcvr.lan.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import dev.mcvr.lan.LanBinding;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.network.ServerConnectionListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(IntegratedServer.class)
public abstract class LanPortMixin {
    // Replace the argument before vanilla records publishedPort and starts its LAN beacon.
    @Redirect(method = "publishServer(Lnet/minecraft/server/MinecraftServer$MultiplayerScope;I)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerConnectionListener;startTcpServerListener(Ljava/net/InetAddress;I)V"))
    private void mcvr$bindLan(ServerConnectionListener listener, InetAddress address, int requested,
                               @Local(argsOnly = true, index = 2) LocalIntRef port) throws IOException {
        port.set(LanBinding.start(requested, candidate -> {
            var channels = ((ListenerAccess) listener).mcvr$listeners();
            synchronized (channels) {
                listener.startTcpServerListener(address, candidate);
                // Read the actual socket, never close and race to re-bind a temporary port.
                var socket = channels.getLast().channel().localAddress();
                if (socket instanceof InetSocketAddress tcp && tcp.getPort() > 0) return tcp.getPort();
                channels.removeLast().channel().close();
                throw new IOException("Missing TCP listener address");
            }
        }));
    }
}
