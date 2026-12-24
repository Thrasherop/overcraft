package dev.overcraft.client.mixin;

import dev.overcraft.client.screen.OverwatchOptionsScreen;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Minecraft's Music &amp; Sounds screen gets an "Overcraft Sounds..." button, so the Overcraft sound settings are there
 * in Minecraft mode too (in hero mode they are the Overwatch options' SOUND tab).
 */
@Mixin(SoundOptionsScreen.class)
abstract class SoundOptionsScreenMixin extends OptionsSubScreen {
	private SoundOptionsScreenMixin(Screen lastScreen, Options options, Component title) {
		super(lastScreen, options, title);
	}

	/** Right under Master Volume, where a player looking for sound levels starts (at the end it was below the fold). */
	@Inject(method = "addOptions", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/OptionsList;addBig(Lnet/minecraft/client/OptionInstance;)V",
		ordinal = 0, shift = At.Shift.AFTER))
	private void overcraft$soundsButton(CallbackInfo ci) {
		Screen self = this;
		this.list.addBig(Button.builder(Component.translatable("overcraft.options.sound.open"),
			b -> this.minecraft.gui.setScreen(OverwatchOptionsScreen.sound(self))).build());
	}
}
