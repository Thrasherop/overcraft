/*
 * Copyright (c) 2025 senseiwells
 * Licensed under the MIT License. See LICENSE file in the project root for details.
 */
package dev.overcraft.vendor.arcade.replay.io

import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile
import kotlin.io.path.name

public object FlashbackIO {
    // Magic number flashback uses to verify that it's a flashback file
    public const val MAGIC_NUMBER: Int = -0x287F177C

    public const val CHUNK_LENGTH: Int = 5 * 60 * 20
    public const val LEVEL_CHUNK_CACHE_SIZE: Int = 10000

    public const val METADATA: String = "metadata.json"
    public const val METADATA_OLD: String = "$METADATA.old"
    public const val CHUNK_CACHES: String = "level_chunk_caches"

    /**
     * Overcraft (#201): the same, each chunk deflated. Uncompressed, one exploring player's recording wrote up to 370 MB in 5
     * minutes to the server's disk. Recordings from before have the folder above, and still play.
     */
    public const val CHUNK_CACHES_DEFLATED: String = "level_chunk_caches_z"

    public const val FILE_EXTENSION: String = "zip"

    public fun isFlashbackFile(path: Path): Boolean {
        return path.isRegularFile() && path.extension == FILE_EXTENSION
    }

    public fun addFileExtension(name: String): String {
        return "$name.$FILE_EXTENSION"
    }

    public fun addFileExtension(path: Path): Path {
        return path.resolveSibling(this.addFileExtension(path.name))
    }

    public fun getChunkCacheFileIndex(index: Int): Int {
        return index / LEVEL_CHUNK_CACHE_SIZE
    }
}