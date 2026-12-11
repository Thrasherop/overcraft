package dev.overcraft.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** An entity's place alone, for a hit test against where its shooter saw it (Shown). */
@Mixin(Entity.class)
public interface EntityPlaceAccessor {
	@Accessor("position")
	void overcraft$setPosition(Vec3 position);
}
