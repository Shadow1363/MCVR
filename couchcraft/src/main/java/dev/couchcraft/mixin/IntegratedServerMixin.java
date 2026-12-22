package dev.couchcraft.mixin;

import dev.couchcraft.CouchConfig;
import dev.couchcraft.context.MatchReturn;
import dev.couchcraft.context.MinigameCatalog;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.couchcraft.context.Couch;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.NameAndId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Runs on the server thread. If the world allows commands, couch guests may use them like the host. */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin implements MinigameCatalog.Access {
    @Override public boolean mcvr$manhunt(){return mcvr$round.manhunt();}
    @Override public MinigameCatalog.Lobby mcvr$lobby(){return mcvr$round.lobby();}
    @Unique private final MatchReturn mcvr$round = new MatchReturn();

    @Inject(method = "tickServer", at = @At("TAIL"))
    private void mcvr$checkRound(java.util.function.BooleanSupplier budget, CallbackInfo ci) {
        mcvr$round.check((IntegratedServer)(Object)this);
    }

	@Inject(method = "getProfilePermissions", at = @At("HEAD"), cancellable = true)
	private void couchcraft$guestsAreFamily(final NameAndId nameAndId, final CallbackInfoReturnable<LevelBasedPermissionSet> cir) {
		if (CouchConfig.get().guestsInheritCheats
			&& Couch.isGuestName(nameAndId.name())
			&& ((IntegratedServer)(Object)this).getWorldData().isAllowCommands()) {
			cir.setReturnValue(LevelBasedPermissionSet.GAMEMASTER);
		}
	}
}
