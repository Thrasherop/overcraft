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

/** Enemy D.Va on foot, out of her destroyed MEKA (#202): drawn as the pilot (HeroModels). */
public class EnemyDvaPilot extends EnemyHeroEntity {
	/** What she or he keeps from a target, m (ours). */
	private static final double NEAR = 3, FAR = 10;

	public EnemyDvaPilot(EntityType<? extends EnemyDvaPilot> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(dev.overcraft.dva.DvaStats.PILOT_HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.DVA;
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
		return Items.IRON_NUGGET;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(dev.overcraft.dva.DvaSounds::of, name);
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
	}
}
