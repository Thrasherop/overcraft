/*
 * Copyright (c) 2025 senseiwells
 * Licensed under the MIT License. See LICENSE file in the project root for details.
 */
package dev.overcraft.vendor.arcade.replay.io.writer.flashback

import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import kotlinx.atomicfu.atomic
import dev.overcraft.vendor.arcade.replay.io.FlashbackIO
import dev.overcraft.vendor.arcade.replay.recorder.settings.RecorderSettings
import dev.overcraft.vendor.arcade.replay.util.flashback.FlashbackAction
import dev.overcraft.vendor.arcade.replay.util.flashback.FlashbackMarker
import dev.overcraft.vendor.arcade.replay.util.flashback.FlashbackMeta
import dev.overcraft.vendor.arcade.utils.JsonUtils
import net.minecraft.core.RegistryAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.RegistryFriendlyByteBuf
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.*
import kotlin.io.path.*

public class FlashbackChunkedWriter(
    private val directory: Path,
    private val access: RegistryAccess,
    settings: RecorderSettings
) {
    private val buffer = RegistryFriendlyByteBuf(Unpooled.buffer(), this.access)

    private var snapshot: SnapshotState = SnapshotState.Empty
    private var action: FlashbackAction? = null
    private var chunk = 0

    private val markers = HashMap<String, FlashbackMarker>()

    private var written = atomic(0L)

    public var meta: FlashbackMeta = FlashbackMeta(worldName = settings.worldName)
        private set

    init {
        this.writeHeader()
        this.meta = this.meta.copy(markers = this.markers)
    }

    public fun startSnapshot() {
        when (this.snapshot) {
            is SnapshotState.Taking -> throw IllegalStateException("Already taking a snapshot")
            is SnapshotState.Complete -> throw IllegalStateException("Cannot take multiple snapshots")
            is SnapshotState.Empty -> {}
        }

        val start = this.buffer.writerIndex()
        this.buffer.writeInt(0)
        this.snapshot = SnapshotState.Taking(start)
    }

    public fun endSnapshot() {
        val snapshot = this.snapshot
        if (snapshot !is SnapshotState.Taking) {
            throw IllegalStateException("Cannot end snapshot if you're not taking a snapshot!")
        }

        val start = snapshot.start
        val end = this.buffer.writerIndex()
        val size = end - start - 4

        this.buffer.writerIndex(start)
        this.buffer.writeInt(size)
        this.buffer.writerIndex(end)

        this.snapshot = SnapshotState.Complete
    }

    public fun writeAction(action: FlashbackAction) {
        return this.writeAction(action) { }
    }

    public fun <T> writeAction(action: FlashbackAction, block: (RegistryFriendlyByteBuf) -> T): T {
        if (this.snapshot is SnapshotState.Empty) {
            throw IllegalStateException("Tried writing action before taking a snapshot!")
        }
        if (this.action != null) {
            throw IllegalStateException("Tried writing action within another action!")
        }
        this.action = action
        val start = this.buffer.writerIndex()
        try {
            // I'm writing the ordinal here, but this should be the id
            // in which the action was registered in #writeHeader.
            // In this case, we know that we register all actions in order
            this.buffer.writeVarInt(action.ordinal)

            return this.writeSizeOf(this.buffer) {
                block.invoke(this.buffer)
            }
        } catch (exception: Exception) {
            // Reset buffer back to the start - just ignore the action entirely
            this.buffer.writerIndex(start)
            throw exception
        } finally {
            this.action = null
        }
    }

    public fun endChunk(tick: Int, forceSnapshot: Boolean) {
        this.flushChunks()
        val name = "c${this.chunk++}.flashback"

        val copy = ByteArray(this.buffer.writerIndex())
        this.buffer.getBytes(0, copy)

        val chunk = this.directory.resolve(name)
        chunk.writeBytes(copy)
        this.written += copy.size.toLong()

        this.meta = this.meta.completeChunk(tick, name, forceSnapshot)
        val meta = this.directory.resolve(FlashbackIO.METADATA)
        if (meta.exists()) {
            meta.moveTo(meta.resolveSibling(FlashbackIO.METADATA_OLD), true)
        }

        JsonUtils.encodeWith(this.meta, FlashbackMeta.CODEC, meta)

        this.snapshot = SnapshotState.Empty
        this.writeHeader()
    }

    public fun writeLevelChunk(fileIndex: Int, block: (FriendlyByteBuf) -> Unit) {
        val buffer = FriendlyByteBuf(Unpooled.buffer())
        try {
            block.invoke(buffer)
            // Overcraft (#201): deflated, fastest level (the zip of a kept segment deflated them anyway)
            val raw = ByteArray(buffer.writerIndex())
            buffer.getBytes(0, raw)
            val out = java.io.ByteArrayOutputStream(raw.size / 4 + 64)
            repeat(4) { out.write(0) }
            val deflater = java.util.zip.Deflater(java.util.zip.Deflater.BEST_SPEED)
            try {
                java.util.zip.DeflaterOutputStream(out, deflater, 8192).use { it.write(raw) }
            } finally {
                deflater.end()
            }
            val copy = out.toByteArray()
            java.nio.ByteBuffer.wrap(copy).putInt(0, copy.size - 4)

            // Overcraft (#201): gathered, not written one by one (see flushChunks)
            if (fileIndex != this.chunkFile) {
                this.flushChunks()
                this.chunkFile = fileIndex
            }
            this.chunkBytes.write(copy)
            this.written += copy.size.toLong()
            if (this.chunkBytes.size() >= CHUNK_BATCH) {
                this.flushChunks()
            }
        } finally {
            buffer.release()
        }
    }

    /** Chunks not written yet, and the cache file they go to. */
    private val chunkBytes = java.io.ByteArrayOutputStream()
    private var chunkFile = 0

    /**
     * Overcraft (#201): the gathered chunks, in one append. Each chunk used to open, append to and close its file: with four
     * players exploring, many small writes a second to the same disk the world saves to.
     */
    private fun flushChunks() {
        if (this.chunkBytes.size() == 0) {
            return
        }
        val path = this.directory.resolve(FlashbackIO.CHUNK_CACHES_DEFLATED).resolve("${this.chunkFile}")
        path.createParentDirectories()
        path.writeBytes(this.chunkBytes.toByteArray(), StandardOpenOption.CREATE, StandardOpenOption.APPEND)
        this.chunkBytes.reset()
    }

    public fun addMarker(ticks: Int, name: String?, color: Int, location: FlashbackMarker.Location?) {
        this.markers["$ticks"] = FlashbackMarker(color, Optional.ofNullable(location), Optional.ofNullable(name))
    }

    @OptIn(ExperimentalPathApi::class)
    public fun close() {
        this.buffer.release()
        this.directory.deleteRecursively()
    }

    public fun getWrittenBytes(): Long {
        return this.written.value + this.buffer.writerIndex()
    }

    private fun writeHeader() {
        this.buffer.writerIndex(0)
        this.buffer.writeInt(FlashbackIO.MAGIC_NUMBER)
        this.buffer.writeVarInt(FlashbackAction.entries.size)
        for (action in FlashbackAction.entries) {
            this.buffer.writeIdentifier(action.id)
        }
    }

    private inline fun <T> writeSizeOf(buffer: ByteBuf, block: () -> T): T {
        val start = buffer.writerIndex()
        buffer.writeInt(0) // No dead beef here :(
        val result = block.invoke()

        val end = buffer.writerIndex()
        val size = end - start - 4

        buffer.writerIndex(start)
        buffer.writeInt(size)
        buffer.writerIndex(end)
        return result
    }

    private sealed interface SnapshotState {
        data object Empty: SnapshotState

        data class Taking(val start: Int): SnapshotState

        data object Complete: SnapshotState
    }

    private companion object {
        /** Overcraft, ours: how many bytes of chunks gather before they're written (about 60 chunks). */
        const val CHUNK_BATCH = 1 shl 20
    }
}
