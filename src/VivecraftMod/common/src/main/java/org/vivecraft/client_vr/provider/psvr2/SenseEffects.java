package org.vivecraft.client_vr.provider.psvr2;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.vivecraft.client.network.ClientNetworking;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.provider.ControllerType;
import org.vivecraft.client_vr.settings.VRSettings;

/** Local events enqueue feedback. Only the VR poll thread sends native commands. */
public final class SenseEffects {
    private final Minecraft mc;
    private final ClientDataHolderVR dh;
    private final VRSettings settings;
    private final PSVR2 vr;
    private Object player;
    private float impact, thunder;
    private long nextImpact, nextBeat, nextWater, nextMine, biteUntil, clickUntil;
    private long chargeDeadline;
    private int chargeSlot;
    private boolean mainRod;
    private float bite;
    // Headset pulse, left and right resistance, gaze opt-in, active gameplay.
    final float[] command = new float[5];

    SenseEffects(Minecraft mc, ClientDataHolderVR dh, PSVR2 vr) {
        this.mc = mc;
        this.dh = dh;
        this.settings = dh.vrSettings;
        this.vr = vr;
    }

    public void damage(ClientboundDamageEventPacket event) {
        if (mc.player == null || event.entityId() != mc.player.getId()) return;
        var type = event.sourceType();
        if (!type.is(DamageTypeTags.IS_EXPLOSION) &&
            (event.sourceDirectId() >= 0 || type.is(DamageTypeTags.IS_FALL))) {
            impact = Math.max(impact, settings.psHit);
        }
    }

    public void explosion(Vec3 center) {
        if (mc.player == null) return;
        float scale = 1 - (float) mc.player.position().distanceTo(center) / 16;
        impact = Math.max(impact, settings.psBlast * scale);
    }

    public void sound(ClientboundSoundPacket sound) {
        if (mc.player != null && sound.getSound().value() == SoundEvents.LIGHTNING_BOLT_THUNDER) {
            double distance = mc.player.distanceToSqr(sound.getX(), sound.getY(), sound.getZ());
            thunder = Math.max(thunder, settings.psThunder * (float) Math.max(0, 1 - Math.sqrt(distance) / 128));
        }
    }

    public void fishing(boolean main, boolean hooked) {
        mainRod = main;
        if (hooked) biteUntil = System.nanoTime() + 180_000_000L;
        bite = Math.max(bite, hooked ? 1f : .15f);
    }

    boolean arrowOffhand() {
        return settings.reverseShootingEye && ClientNetworking.supportsReversedBow();
    }

    boolean bowInput() {
        return settings.psBow > 0 && mc.player != null && dh.bowTracker.isNotched() &&
            dh.bowTracker.isActive(mc.player);
    }

    private void pulse(boolean main, float percent) {
        if (percent > 0) vr.triggerHapticPulse(main ? ControllerType.RIGHT : ControllerType.LEFT,
            .045f, 160, Math.min(1, percent / 100), 0);
    }

    private void both(float percent) {
        pulse(true, percent);
        pulse(false, percent);
    }

    void update(boolean active, boolean reversed, long now) {
        java.util.Arrays.fill(command, 0);
        var p = mc.player;
        if (!active || p == null || p != player || !p.isAlive() || mc.isPaused()) {
            player = p;
            impact = thunder = bite = 0;
            chargeDeadline = now;
            nextImpact = nextBeat = nextWater = nextMine = biteUntil = clickUntil = now;
            return;
        }
        command[4] = 1;
        command[3] = settings.psGaze ? 1 : 0;
        if (impact > 0 && now >= nextImpact) {
            command[0] = Math.min(.4f, impact * .004f);
            nextImpact = now + 400_000_000L;
        }
        impact = 0;
        if (thunder > 0) both(thunder);
        thunder = 0;
        if (settings.psHeart > 0 && p.getHealth() <= p.getMaxHealth() / 4 && now >= nextBeat) {
            both(settings.psHeart * .45f);
            nextBeat = now + 950_000_000L;
        }
        if (settings.psWater > 0 && p.isUnderWater() && now >= nextWater) {
            both(settings.psWater * .3f);
            nextWater = now + 1_600_000_000L;
        }
        if (settings.psMining > 0 && now >= nextMine && mc.gameMode != null &&
            mc.gameMode.isDestroying() && mc.hitResult instanceof BlockHitResult hit) {
            var pos = hit.getBlockPos();
            float hardness = p.level().getBlockState(pos).getDestroySpeed(p.level(), pos);
            if (hardness >= 0) pulse(true, settings.psMining * Math.min(1, .2f + hardness / 4));
            nextMine = now + 150_000_000L;
        }
        int main = reversed ? 1 : 2, use = 3 - main;
        if (bowInput() && dh.bowTracker.isDrawing()) {
            float draw = Math.clamp(dh.bowTracker.getDrawPercent(), 0f, 1f);
            command[arrowOffhand() ? use : main] = settings.psBow * (.2f + .8f * draw);
        }
        ItemStack used = p.getUseItem();
        boolean loading = settings.psCrossbow > 0 && used.getItem() instanceof CrossbowItem &&
            !CrossbowItem.isCharged(used);
        if (loading) {
            chargeDeadline = now + 250_000_000L;
            chargeSlot = p.getUsedItemHand().ordinal();
            command[use] = settings.psCrossbow * .45f;
        } else {
            ItemStack held = chargeSlot == 0 ? p.getMainHandItem() : p.getOffhandItem();
            if (!(held.getItem() instanceof CrossbowItem)) {
                chargeDeadline = clickUntil = now;
            } else if (!CrossbowItem.isCharged(held)) {
                clickUntil = now;
            } else if (now < chargeDeadline) {
                clickUntil = now + 90_000_000L;
                chargeDeadline = now;
            }
            if (now < clickUntil) command[use] = settings.psCrossbow;
        }

        if (p.fishing != null && (mainRod ? p.getMainHandItem() : p.getOffhandItem()).getItem() instanceof FishingRodItem) {
            pulse(mainRod, bite * settings.psFish);
            if (now < biteUntil) command[use] = settings.psFish * .65f;
        } else biteUntil = now;
        bite = 0;
    }
}
