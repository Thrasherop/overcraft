package dev.overcraft.mixin.diag;

import dev.overcraft.diag.Diag;
import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each command a player runs, into the day's log (a /tp, a /fill or a /kill can be the moment before a spike). */
@Mixin(Commands.class)
public abstract class CommandsDiagMixin {
	@Inject(method = "performCommand", at = @At("HEAD"))
	private void overcraft$command(ParseResults<CommandSourceStack> parsed, String command, CallbackInfo ci) {
		CommandSourceStack sender = parsed.getContext().getSource();
		if (sender.getPlayer() != null) {
			Diag.line("S", "COMMAND " + sender.getTextName() + ": /" + (command.startsWith("/") ? command.substring(1) : command));
		} else {
			Diag.event("S", "COMMAND " + sender.getTextName() + ": " + command);
		}
	}
}
