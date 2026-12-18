package dev.couchcraft.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.ProfileResult;
import dev.couchcraft.context.Couch;
import dev.couchcraft.net.OnlineGuest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class OnlineMinecraftMixin {
	@Unique
	private OnlineGuest couchcraft$seat() {
		if (!((Minecraft)(Object)this).isSameThread()) return null;
		var seat = Couch.current();
		return seat == null ? null : seat.online;
	}

	@Inject(method = "getUser", at = @At("HEAD"), cancellable = true)
	private void couchcraft$getUser(CallbackInfoReturnable<User> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.user);
	}

	@Inject(method = "getProfileKeyPairManager", at = @At("HEAD"), cancellable = true)
	private void couchcraft$getProfileKeyPairManager(CallbackInfoReturnable<ProfileKeyPairManager> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.keys);
	}

	@Inject(method = "getProfileResult", at = @At("HEAD"), cancellable = true)
	private void couchcraft$getProfileResult(CallbackInfoReturnable<ProfileResult> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.profile);
	}

	@Inject(method = "getGameProfile", at = @At("HEAD"), cancellable = true)
	private void couchcraft$getGameProfile(CallbackInfoReturnable<GameProfile> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.profile.profile());
	}

	@Inject(method = "userProperties", at = @At("HEAD"), cancellable = true)
	private void couchcraft$userProperties(CallbackInfoReturnable<UserApiService.UserProperties> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.properties);
	}

	@Inject(method = "getTelemetryManager", at = @At("HEAD"), cancellable = true)
	private void couchcraft$getTelemetryManager(CallbackInfoReturnable<ClientTelemetryManager> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.telemetry);
	}

	@Inject(method = "getPlayerSocialManager", at = @At("HEAD"), cancellable = true)
	private void couchcraft$getPlayerSocialManager(CallbackInfoReturnable<PlayerSocialManager> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.social);
	}

	@Inject(method = "getReportingContext", at = @At("HEAD"), cancellable = true)
	private void couchcraft$getReportingContext(CallbackInfoReturnable<ReportingContext> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.reports);
	}

	@Inject(method = "isNameBanned", at = @At("HEAD"), cancellable = true)
	private void couchcraft$isNameBanned(CallbackInfoReturnable<Boolean> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.profile.actions().contains(com.mojang.authlib.services.ProfileActionType.FORCED_NAME_CHANGE));
	}

	@Inject(method = "isBlocked", at = @At("HEAD"), cancellable = true)
	private void couchcraft$isBlocked(java.util.UUID id, CallbackInfoReturnable<Boolean> result) {
		var guest = couchcraft$seat();
		if (guest != null) result.setReturnValue(guest.social.shouldHideMessageFrom(id));
	}

	@Inject(method = "updateReportEnvironment", at = @At("HEAD"), cancellable = true)
	private void couchcraft$preserveReports(CallbackInfo ci) {
		if (couchcraft$seat() != null) ci.cancel();
	}
}
