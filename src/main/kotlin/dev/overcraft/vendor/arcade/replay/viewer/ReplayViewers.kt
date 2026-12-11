/*
 * Copyright (c) 2025 senseiwells
 * Licensed under the MIT License. See LICENSE file in the project root for details.
 */
package dev.overcraft.vendor.arcade.replay.viewer

import kotlinx.coroutines.*
import kotlin.time.Duration.Companion.milliseconds
import dev.overcraft.vendor.arcade.replay.io.ReplayFormat
import net.minecraft.server.level.ServerPlayer
import java.nio.file.Path
import java.util.*
import kotlin.io.path.extension

public object ReplayViewers {
    private val viewers = LinkedHashMap<UUID, ReplayViewer>()

    @JvmStatic
    public fun create(path: Path, player: ServerPlayer): ReplayViewer {
        if (this.viewers.containsKey(player.uuid)) {
            throw IllegalArgumentException("Player is already viewing a replay")
        }

        val format = ReplayFormat.formatOf(path)
            ?: throw IllegalStateException("Tried to read unknown replay file type: ${path.extension}")

        val viewer = ReplayViewer(format.reader(path), player.connection)
        this.viewers[player.uuid] = viewer
        return viewer
    }

    /**
     * Overcraft (POTG): what a viewer needs of Kotlin's coroutines, used once on the calling thread, so the first replay of a
     * session doesn't read it from the disk on the server's thread (PotgReplay.warm).
     */
    @OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
    @JvmStatic
    public fun warm() {
        newSingleThreadContext("replay-warm").use { context ->
            runBlocking {
                val scope = CoroutineScope(context + Job())
                scope.launch {
                    for (i in sequence { yield(1) }) {
                        delay(i.milliseconds)
                    }
                }.join()
                scope.coroutineContext.cancelChildren()
            }
        }
    }

    @JvmStatic
    public fun remove(uuid: UUID): ReplayViewer? {
        return this.viewers.remove(uuid)
    }

    @JvmStatic
    public fun has(uuid: UUID): Boolean {
        return this.viewers.containsKey(uuid)
    }

    @JvmStatic
    public fun viewers(): Collection<ReplayViewer> {
        return Collections.unmodifiableCollection(this.viewers.values)
    }
}