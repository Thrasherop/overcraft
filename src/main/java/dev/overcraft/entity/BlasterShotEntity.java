package dev.overcraft.entity;

import dev.overcraft.Ow;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.mercy.MercyStats;
import dev.overcraft.registry.OcEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One shot of Mercy's Caduceus Blaster (her graph 006D: projectile entity 0158): 20 damage, double on the head, 50 m/s
 * (100 in Valkyrie), gone after 5 s. Enemies only: allies don't stop it. No falloff, no spread.
 */
public class BlasterShotEntity extends OwProjectile {
	@Override
	public double barrierDamage() {
		// what an enemy barrier or Kinetic Grasp takes when it stops it (the critique of 2026-11-02: 0 before)
		return dev.overcraft.mercy.MercyStats.BLASTER_DAMAGE;
	}

	/** The shot's life (s): her data's 5 s lifetime. */
	private static final double LIFETIME = 5;

	public BlasterShotEntity(EntityType<? extends BlasterShotEntity> type, Level level) {
		super(type, level);
	}

	public BlasterShotEntity(LivingEntity owner, Level level) {
		super(OcEntities.BLASTER_SHOT, owner, level, new ItemStack(Items.SNOWBALL));
		this.enemyShooter = owner instanceof dev.overcraft.entity.enemy.EnemyMercy mob ? mob : null;
	}

	/** The enemy Mercy who shot it (#202), kept: once dead and gone, her id finds nobody, and the shot still lands. */
	private dev.overcraft.entity.enemy.@org.jspecify.annotations.Nullable EnemyMercy enemyShooter;

	private @org.jspecify.annotations.Nullable Entity shooter() {
		Entity owner = getOwner();
		return owner == null ? enemyShooter : owner;
	}

	@Override
	public float hitRadius() {
		return (float) MercyStats.BLASTER_RADIUS;
	}

	@Override
	protected Item getDefaultItem() {
		return Items.SNOWBALL;
	}

	@Override
	protected int lifetime() {
		return Ow.ticks(LIFETIME);
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && entity != shooter()
			&& !(shooter() instanceof LivingEntity owner && entity instanceof LivingEntity living && Allies.isAlly(owner, living)
			&& !Allies.canHurt(owner, living));
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		if (level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity && shooter() instanceof dev.overcraft.entity.enemy.EnemyMercy mob) {
			// an enemy Mercy's (#202): her own damage, scaled by the difficulty on a player
			mob.shotHit(this, server, hit.getEntity(), hit.getLocation());
			discard();
			return;
		}
		if (!(level() instanceof ServerLevel level) || !(getOwner() instanceof LivingEntity owner)) {
			discard();
			return;
		}
		EnderDragonPart part = hit.getEntity() instanceof EnderDragonPart p ? p : null;
		LivingEntity target = part != null ? part.parentMob : hit.getEntity() instanceof LivingEntity living ? living : null;
		Vec3 at = hit.getLocation();
		if (target != null && Allies.canHurt(owner, target)) {
			boolean crit = part != null ? part == part.parentMob.head : dev.overcraft.hero.Headshot.crossed(target, at, getDeltaMovement(), hitRadius());
			double damage = MercyStats.BLASTER_DAMAGE * (crit ? MercyStats.BLASTER_CRIT : 1);
			float dealt = part != null ? Combat.damagePart(level, part, damageSources().thrown(this, owner), damage, dev.overcraft.hero.Blow.weapon(crit).by(dev.overcraft.hero.Hero.MERCY))
				: Combat.damage(target, damageSources().thrown(this, owner), damage, dev.overcraft.hero.Blow.weapon(crit).by(dev.overcraft.hero.Hero.MERCY));
			if (owner instanceof Player mercy) {
				Combat.credit(mercy, dealt, target);
				Combat.addFireForDamage(mercy, dealt, target);
				if (mercy instanceof ServerPlayer shooter && dealt > 0) {
					Effects.hitMarker(shooter, target, crit);
				}
			}
			Effects.play(level, "blaster_hit", at, getDeltaMovement(), null, 0, owner);
			// 01E2: hers to her, the other at the hit for everyone else
			if (owner instanceof ServerPlayer mercy) {
				dev.overcraft.hero.HeroSounds.split(mercy, dev.overcraft.registry.OcSounds.MERCY_BLASTER_HIT,
					dev.overcraft.registry.OcSounds.MERCY_BLASTER_HIT_3P, at);
			}
		} else if (target == null) {
			// not a creature (an end crystal, a boat): hit as an arrow does
			hit.getEntity().hurtServer(level, damageSources().thrown(this, owner), (float) Ow.hp(MercyStats.BLASTER_DAMAGE));
		}
		discard();
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		super.onHitBlock(hit);
		if (level() instanceof ServerLevel level) {
			Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
			Effects.play(level, "blaster_hit_block", hit.getLocation(), normal, null, 0, getOwner());
			// contact set 00F7, the default material's pair, at the hit for everyone
			Vec3 at = hit.getLocation();
			level.playSound(null, at.x, at.y, at.z, dev.overcraft.registry.OcSounds.MERCY_BLASTER_HIT_BLOCK,
				net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
			discard();
		}
	}
}
