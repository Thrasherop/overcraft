package dev.overcraft.mixin.diag;

import dev.overcraft.diag.CrashDiag;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.CrashReport;
import net.minecraft.ReportType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every saved crash report, server's or client's: the diagnostics write theirs and add a section to it (CrashDiag). */
@Mixin(CrashReport.class)
public abstract class CrashReportDiagMixin {
	@Inject(method = "saveToFile(Ljava/nio/file/Path;Lnet/minecraft/ReportType;Ljava/util/List;)Z", at = @At("HEAD"))
	private void overcraft$diag(Path file, ReportType type, List<String> comments, CallbackInfoReturnable<Boolean> cir) {
		CrashDiag.saving((CrashReport) (Object) this);
	}
}
