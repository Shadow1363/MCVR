package dev.couchcraft.input;

import dev.couchcraft.CouchConfig;
import dev.couchcraft.context.Couch;
import dev.couchcraft.context.PlayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/**
 * Keyboard movement plus true analog movement from the player's left stick. Installed for every local player,
 * so a single keyboard player is unaffected and a controller player walks at any speed between sneak and run.
 */
public final class CouchInput extends KeyboardInput {


	public CouchInput(final Options options) {
		super(options);
	}

	@Override
	public void tick() {
		super.tick();
		PlayerContext context = Couch.current();
		if (context == null || context.pad == null || Minecraft.getInstance().gui.screen() != null) {
			return;
		}

		float[] stick = PadMath.radial(context.pad.leftX(), context.pad.leftY(), CouchConfig.get().stickDeadzone);
		float left = -stick[0];
		float forward = -stick[1];
		Input keys = this.keyPresses;
		boolean crouch = keys.shift() || context.controller.crouching();
		boolean remote = !Minecraft.getInstance().hasSingleplayerServer();
		int dx = PadMath.direction(left, forward);
		int dz = PadMath.direction(forward, left);
		boolean stickActive = remote ? dx != 0 || dz != 0 : left != 0 || forward != 0;
		// The stick takes priority over stale HID keys. Let keyboard movement resume at rest.
		this.keyPresses = new Input(
			stickActive ? dz > 0 : keys.forward(), stickActive ? dz < 0 : keys.backward(),
			stickActive ? dx > 0 : keys.left(), stickActive ? dx < 0 : keys.right(),
			keys.jump() || context.pad.held(Gamepad.A), crouch, keys.sprint()
		);
		if (stickActive) this.moveVector = remote ? new Vec2(dx, dz).normalized() : new Vec2(left, forward);
	}
}
