package dev.overcraft.mixin;

import dev.overcraft.diag.DiskDiag;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionFileVersion;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On a disk that can't keep up, the world's chunks are written without waiting for each one (#195, #201). With
 * {@code sync-chunk-writes} (Minecraft's default) a chunk is two writes that each wait for the disk to confirm them. On the players'
 * server one such wait took a quarter of a second, so chunks were saved far slower than four players explored: the rest
 * waited in memory, the game froze whenever it needed a chunk behind them, and /stop had the whole pile to write.
 *
 * <p>So once the pile is deep and the disk slow ({@link DiskDiag#dontWait}), or the server is stopping, a region file is switched to
 * plain writes, and confirmed whole instead: every 30 s while it's written to, and when it closes (Minecraft's own
 * {@code force(true)}; a stop ends with that for every file). A crash of the game loses nothing more than before (the system
 * already has the writes), and a power cut less than the pile in memory would have been. On a healthy disk nothing changes.
 */
@Mixin(RegionFile.class)
public abstract class RegionFileWaitMixin {
	/** Ours: how often a file written without waiting is confirmed whole. */
	@Unique
	private static final long overcraft$CONFIRM_NANOS = 30_000_000_000L;

	@Shadow
	@Final
	@Mutable
	private FileChannel file;
	@Shadow
	@Final
	private Path path;
	@Unique
	private boolean overcraft$sync;
	/** When this file, switched to plain writes, was last confirmed. */
	@Unique
	private long overcraft$confirmed;
	@Unique
	private boolean overcraft$plain;

	@Inject(method = "<init>(Lnet/minecraft/world/level/chunk/storage/RegionStorageInfo;Ljava/nio/file/Path;Ljava/nio/file/Path;Lnet/minecraft/world/level/chunk/storage/RegionFileVersion;Z)V", at = @At("RETURN"))
	private void overcraft$opened(RegionStorageInfo info, Path path, Path externalFileDir, RegionFileVersion version, boolean sync, CallbackInfo ci) {
		overcraft$sync = sync;
	}

	@Inject(method = "write(Lnet/minecraft/world/level/ChunkPos;Ljava/nio/ByteBuffer;)V", at = @At("HEAD"))
	private void overcraft$beforeWrite(ChunkPos pos, ByteBuffer data, CallbackInfo ci) throws IOException {
		overcraft$switch();
		DiskDiag.devSlow(overcraft$sync ? 2 : 0);
	}

	@Inject(method = "write(Lnet/minecraft/world/level/ChunkPos;Ljava/nio/ByteBuffer;)V", at = @At("RETURN"))
	private void overcraft$afterWrite(ChunkPos pos, ByteBuffer data, CallbackInfo ci) throws IOException {
		if (overcraft$plain && !DiskDiag.stopping() && System.nanoTime() - overcraft$confirmed > overcraft$CONFIRM_NANOS) {
			DiskDiag.devSlow(1);
			file.force(true);
			overcraft$confirmed = System.nanoTime();
		}
	}

	@Inject(method = "clear", at = @At("HEAD"))
	private void overcraft$beforeClear(ChunkPos pos, CallbackInfo ci) throws IOException {
		overcraft$switch();
	}

	/** (On the disk's own thread, the only one that uses this file.) */
	@Unique
	private void overcraft$switch() throws IOException {
		if (overcraft$sync && DiskDiag.dontWait()) {
			FileChannel plain = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE);
			FileChannel before = file;
			file = plain;
			overcraft$sync = false;
			overcraft$plain = true;
			overcraft$confirmed = System.nanoTime();
			before.close();
		}
	}
}
