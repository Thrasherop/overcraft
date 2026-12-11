package dev.overcraft.entity.enemy;

import dev.overcraft.hero.Hero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Enemy Lifeweaver (#202). */
public class EnemyLifeweaver extends EnemyHeroEntity {
	/** What she or he keeps from a target, m (ours). */
	private static final double NEAR = 6, FAR = 16;

	public EnemyLifeweaver(EntityType<? extends EnemyLifeweaver> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(dev.overcraft.lifeweaver.LifeweaverStats.HEALTH + dev.overcraft.lifeweaver.LifeweaverStats.SHIELDS, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.LIFEWEAVER;
	}

	@Override
	protected double near() {
		return NEAR;
	}

	@Override
	protected double far() {
		return FAR;
	}

	@Override
	protected Item dropItem() {
		return Items.PINK_PETALS;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return null;
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
	}
}
