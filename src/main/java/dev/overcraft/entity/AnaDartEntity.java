package dev.overcraft.entity;

import dev.overcraft.Ow;
import dev.overcraft.ana.Ana;
import dev.overcraft.ana.AnaStats;
import dev.overcraft.hero.Allies;
import dev.overcraft.registry.OcEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * One unscoped Biotic Rifle dart (her rifle graph 0B94, projectile 15B7): 125 m/s, straight, gone after 5 s. It hits an
 * enemy within 0.15 m (Minecraft's own hit test, with that margin) and a hurt ally within 0.3 m (its own sweep, below);
 * allies at full health don't stop it, and it never heals Ana herself (tools/reference/ana.md "Biotic Rifle"). What it
 * hits takes 75, heal or damage, over 0.5 s (Ana.dose).
 */
public class AnaDartEntity extends OwProjectile {
	@Override
	public double barrierDamage() {
		// what an enemy barrier or Kinetic Grasp takes when it stops it (the critique of 2026-11-02: 0 before)
		return dev.overcraft.ana.AnaStats.RIFLE_DAMAGE;
	}

	public AnaDartEntity(EntityType<? extends AnaDartEntity> type, Level level) {
		super(type, level);
	}

	public AnaDartEntity(LivingEntity owner, Level level) {
		super(OcEntities.ANA_DART, owner, level, new ItemStack(Items.ARROW));
		this.enemyShooter = owner instanceof dev.overcraft.entity.enemy.EnemyAna mob ? mob : null;
	}

	/** The enemy Ana who shot it (#202), kept: once dead and gone, her id finds nobody, and the shot still lands. */
	private dev.overcraft.entity.enemy.@org.jspecify.annotations.Nullable EnemyAna enemyShooter;

	private @org.jspecify.annotations.Nullable Entity shooter() {
		Entity owner = getOwner();
		return owner == null ? enemyShooter : owner;
	}

	@Override
	public float hitRadius() {
		return (float) AnaStats.DART_RADIUS_ENEMY;
	}

	@Override
	protected Item getDefaultItem() {
		return Items.ARROW;
	}

	@Override
	protected int lifetime() {
		return Ow.ticks(AnaStats.DART_LIFETIME);
	}

	/** Minecraft's hit test takes enemies only; allies are this dart's own sweep's. */
	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && entity != shooter()
			&& !(shooter() instanceof LivingEntity owner && entity instanceof LivingEntity living && Allies.isAlly(owner, living));
	}

	@Override
	public void tick() {
		if (level() instanceof ServerLevel level && getOwner() instanceof ServerPlayer owner && isAlive()) {
			LivingEntity ally = hurtAllyAhead(owner);
			if (ally != null) {
				Ana.dose(owner, ally, true, this, position());
				discard();
				return;
			}
		} else if (level() instanceof ServerLevel level && shooter() instanceof dev.overcraft.entity.enemy.EnemyAna mob && isAlive()) {
			// an enemy Ana's (#202): the same sweep, for her side
			LivingEntity ally = hurtAllyAhead(mob);
			if (ally != null) {
				mob.dose(level, ally, true, this, position());
				discard();
				return;
			}
		}
		super.tick();
	}

	/** The nearest hurt ally (not Ana) whose box, widened by the ally radius, lies on this tick's flight. */
	private LivingEntity hurtAllyAhead(LivingEntity owner) {
		Vec3 from = position();
		Vec3 to = from.add(getDeltaMovement());
		double r = AnaStats.DART_RADIUS_ALLY;
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(r + 1))) {
			if (e == owner || !e.isAlive() || e.getHealth() >= e.getMaxHealth() || !Allies.isAlly(owner, e)) {
				continue;
			}
			Optional<Vec3> hit = dev.overcraft.hero.Combat.clipEntity(e, r, from, to);
			if (hit.isPresent() && hit.get().distanceToSqr(from) < bestDist) {
				best = e;
				bestDist = hit.get().distanceToSqr(from);
			}
		}
		return best;
	}

	@Override
	protected void onHitBlock(net.minecraft.world.phys.BlockHitResult hit) {
		if (level() instanceof ServerLevel level) {
			dev.overcraft.hero.HeroSounds.at(level, dev.overcraft.registry.OcSounds.ANA_HIT_BLOCK, hit.getLocation(), 32);
			dev.overcraft.hero.Effects.play(level, "ana_hit_block", hit.getLocation(),
				net.minecraft.world.phys.Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()), null, 0, getOwner());
		}
		super.onHitBlock(hit);
		// it ends on the world (its hit effect is a mark on the face): left alive it hit the ground again every tick
		if (!level().isClientSide()) {
			discard();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		if (level() instanceof ServerLevel server && shooter() instanceof dev.overcraft.entity.enemy.EnemyAna mob) {
			// an enemy Ana's (#202): her own dose, scaled by the difficulty on a player
			if (hit.getEntity() instanceof LivingEntity living && Allies.canHurt(mob, living)) {
				mob.dose(server, living, false, this, hit.getLocation());
			} else if (!(hit.getEntity() instanceof LivingEntity) && !(hit.getEntity() instanceof EnderDragonPart)) {
				hit.getEntity().hurtServer(server, mob.shotSource(this), (float) Ow.hp(AnaStats.RIFLE_DAMAGE));
			}
			discard();
			return;
		}
		if (!(level() instanceof ServerLevel level) || !(getOwner() instanceof ServerPlayer owner)) {
			discard();
			return;
		}
		EnderDragonPart part = hit.getEntity() instanceof EnderDragonPart p ? p : null;
		LivingEntity target = part != null ? part.parentMob : hit.getEntity() instanceof LivingEntity living ? living : null;
		if (target != null && Allies.canHurt(owner, target)) {
			Ana.dose(owner, target, false, this, hit.getLocation());
		} else if (target == null) {
			// not a creature (an end crystal, a boat): hit as an arrow does
			hit.getEntity().hurtServer(level, damageSources().thrown(this, owner), (float) Ow.hp(AnaStats.RIFLE_DAMAGE));
		}
		discard();
	}
}
