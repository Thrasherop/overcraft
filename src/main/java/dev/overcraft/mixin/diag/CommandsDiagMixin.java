package dev.overcraft.mixin.diag;

import dev.overcraft.diag.Diag;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each command a player runs, into the day's log (a /tp, a /fill or a /kill can be the moment before a spike). */
@Mixin(Commands.class)
public abstract class CommandsDiagMixin {
	@Inject(method = "performCommand(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/commands/ParseBox$Result;Ljava/lang/String;)V", at = @At("HEAD"))
	private static void overcraft$command(CommandSourceStack sender, net.minecraft.commands.ParseBox.Result parsed, String command, CallbackInfo ci) {
		if (sender.getPlayer() != null) {
			Diag.line("S", "COMMAND " + sender.getTextName() + ": /" + (command.startsWith("/") ? command.substring(1) : command));
		} else {
			Diag.event("S", "COMMAND " + sender.getTextName() + ": " + command);
		}
	}
}
