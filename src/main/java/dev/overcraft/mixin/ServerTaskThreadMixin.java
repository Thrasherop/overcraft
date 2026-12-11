package dev.overcraft.mixin;

import dev.overcraft.diag.StopRace;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.util.thread.BlockableEventLoop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * /stop hung for good (owner, 2026-12-10: "/stop halts ... I haven't seen it successfully finish saving"; #195). Once Minecraft's server
 * is marked stopped, {@code server.execute} runs the task at once on whatever thread called it
 * ({@code MinecraftServer.scheduleExecutables}): a disk thread finishing an entity chunk that was still loading, our replay
 * writer. Each run counts itself in and out of {@code ReentrantBlockableEventLoop.reentrantCount}, a plain int the server's
 * thread counts in too, so two at once can lose a count. Left at anything but 0 the server thinks it's inside a task for ever,
 * {@code haveTime()} is always true and the stop's {@code waitUntilNextTick} never returns: nothing more is saved (seen: -1,
 * ten minutes in). The count is the server thread's own, so a task on another thread now runs without touching it.
 */
@Mixin(MinecraftServer.class)
public abstract class ServerTaskThreadMixin {
	@Inject(method = "doRunTask(Lnet/minecraft/server/TickTask;)V", at = @At("HEAD"), cancellable = true)
	private void overcraft$otherThread(TickTask task, CallbackInfo ci) {
		if (((MinecraftServer) (Object) this).isSameThread() || StopRace.guardOff) {
			return;
		}
		ci.cancel();
		try {
			task.run();
		} catch (Exception e) {
			// as BlockableEventLoop.doRunTask
			dev.overcraft.Overcraft.LOG.error("Error executing task on {}", Thread.currentThread().getName(), e);
			if (BlockableEventLoop.isNonRecoverable(e)) {
				throw e;
			}
		}
	}
}
