package dev.overcraft.mixin.diag;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The chunks a level holds, for the diagnostics to tell full ones from the half-generated ring. */
@Mixin(ChunkMap.class)
public interface ChunkMapDiagAccessor {
	@Accessor("visibleChunkMap")
	Long2ObjectLinkedOpenHashMap<ChunkHolder> overcraft$holders();
}
