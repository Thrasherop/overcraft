package dev.overcraft.client;

import net.minecraft.client.Minecraft;

/**
 * Asleep, stunned, knocked down or lifted, a player's hands are still in Minecraft mode too (#202: an enemy Ana sleeps plain players): no
 * hitting, mining, placing, eating or opening. In hero mode the server already refuses their keys (HeroManager.controls). Their feet are
 * KeyboardInputMixin's.
 */
public final class ClientHeld {
	private ClientHeld() {
	}

	public static boolean still() {
		var player = Minecraft.getInstance().player;
		return player != null && !dev.overcraft.hero.Combat.devFixOff && Boolean.TRUE.equals(player.getAttached(dev.overcraft.hero.HeroManager.ASLEEP));
	}
}
