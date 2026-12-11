package dev.overcraft.mixin.diag;

import dev.overcraft.diag.DiskDiag;
import java.nio.file.Path;
import java.util.SequencedMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.IOWorker;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The world's disk writes for the diagnostics (DiskDiag): how long each takes, and how many wait. One worker per folder of region files. */
@Mixin(IOWorker.class)
public abstract class IOWorkerDiagMixin implements DiskDiag.Queue {
	@Shadow
	@Final
	private SequencedMap<ChunkPos, ?> pendingWrites;
	@Unique
	private boolean overcraft$sync;
	@Unique
	private long overcraft$start;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void overcraft$opened(RegionStorageInfo info, Path dir, boolean sync, CallbackInfo ci) {
		overcraft$sync = sync;
		DiskDiag.opened(this);
	}

	@Inject(method = "runStore", at = @At("HEAD"))
	private void overcraft$writeBegin(CallbackInfo ci) {
		overcraft$start = System.nanoTime();
	}

	@Inject(method = "runStore", at = @At("RETURN"))
	private void overcraft$writeEnd(CallbackInfo ci) {
		DiskDiag.wrote(System.nanoTime() - overcraft$start, overcraft$sync);
	}

	@Inject(method = "close", at = @At("RETURN"))
	private void overcraft$closed(CallbackInfo ci) {
		DiskDiag.closed(this);
	}

	@Override
	public int overcraft$waiting() {
		return pendingWrites.size();
	}
}
