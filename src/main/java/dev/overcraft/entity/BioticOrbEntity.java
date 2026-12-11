package dev.overcraft.entity;

import dev.overcraft.Ow;
import dev.overcraft.entity.enemy.EnemyMoira;
import dev.overcraft.moira.Moira;
import dev.overcraft.moira.MoiraStats;
import dev.overcraft.registry.OcEntities;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Moira's Biotic Orb (entities 1E60 heal / 1E61 damage, graphs 10FF / 1100; moira-map.md): no model, only its effect (MoiraFx.orb). It
 * flies straight at 20 m/s, slowed to 5.5 while someone is in its reach, bounces off blocks (up to 99 times), passes through every
 * creature, and goes after 7 s or once its pool is spent ({@link Moira#orbTick}). Its kind is synced for her clients' look. Not saved.
 */
public class BioticOrbEntity extends OwProjectile {
	private static final EntityDataAccessor<Boolean> HEAL = SynchedEntityData.defineId(BioticOrbEntity.class, EntityDataSerializers.BOOLEAN);
	/** Its way (unit) and the pool it has left (Overwatch points). */
	private Vec3 dir = new Vec3(0, 0, 1);
	public double pool;
	private int bounces;
	/** Whether someone was in reach on its last tick (it moves at 5.5 then). */
	public boolean slowed;
	/** Ethical Nourishment: the allies it has given its 30 at once. */
	public final java.util.Set<Integer> nourished = new java.util.HashSet<>();

	public BioticOrbEntity(EntityType<? extends BioticOrbEntity> type, Level level) {
		super(type, level);
	}

	public BioticOrbEntity(LivingEntity owner, Level level, boolean heal) {
		super(OcEntities.BIOTIC_ORB, owner, level, new ItemStack(Items.ENDER_PEARL));
		entityData.set(HEAL, heal);
		pool = heal ? MoiraStats.ORB_HEAL_POOL : MoiraStats.ORB_DAMAGE_POOL;
		enemyShooter = owner instanceof EnemyMoira mob ? mob : null;
	}

	/** The enemy Moira who threw it (#202), kept as FragEntity.enemyShooter is: dead and removed, getOwner() no longer finds her, and it flies on. */
	private @Nullable EnemyMoira enemyShooter;

	/** Hers while she's in its world, dead or alive; null for a player's. */
	private @Nullable EnemyMoira enemyMoira() {
		return enemyShooter != null && enemyShooter.level() == level() ? enemyShooter : null;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(HEAL, true);
	}

	public boolean heal() {
		return entityData.get(HEAL);
	}

	@Override
	protected Item getDefaultItem() {
		return Items.ENDER_PEARL;
	}

	@Override
	protected int lifetime() {
		return Ow.ticks(MoiraStats.ORB_TIME);
	}

	@Override
	public void launch(Vec3 from, Vec3 direction, double speed) {
		super.launch(from, direction, speed);
		dir = direction.normalize();
	}

	/** Reversal: it turns back the way it came. */
	public void reverse() {
		dir = dir.scale(-1);
		setDeltaMovement(getDeltaMovement().scale(-1));
		needsSync = true;
	}

	@Override
	public void tick() {
		if (!level().isClientSide()) {
			double speed = Ow.speed(MoiraStats.ORB_SPEED * (slowed ? MoiraStats.ORB_SLOW : 1));
			setDeltaMovement(dir.scale(speed));
		}
		super.tick();
		if (level() instanceof ServerLevel && isAlive()) {
			if (getOwner() instanceof ServerPlayer owner && owner.level() == level()) {
				Moira.orbTick(owner, this);
			} else if (enemyMoira() instanceof EnemyMoira mob) {
				// an enemy Moira's: the same numbers, the mob's own rules
				mob.orbTick(this);
			} else {
				// her gone (another world, logged out): it goes with her
				discard();
			}
		}
	}

	/** It passes through everyone (W: it hits by its reach, not by touch). */
	@Override
	protected boolean canHitEntity(Entity entity) {
		return false;
	}

	/** A block: it bounces off the face, its speed kept (ours, moira-map.md: the speed fields unread). */
	@Override
	protected void onHitBlock(BlockHitResult hit) {
		super.onHitBlock(hit);
		if (!(level() instanceof ServerLevel)) {
			return;
		}
		if (++bounces > MoiraStats.ORB_BOUNCES) {
			discard();
			return;
		}
		Direction face = hit.getDirection();
		dir = new Vec3(face.getAxis() == Direction.Axis.X ? -dir.x : dir.x, face.getAxis() == Direction.Axis.Y ? -dir.y : dir.y,
			face.getAxis() == Direction.Axis.Z ? -dir.z : dir.z).normalize();
		setPos(hit.getLocation().add(face.getStepX() * 0.16, face.getStepY() * 0.16, face.getStepZ() * 0.16));
		setDeltaMovement(dir.scale(getDeltaMovement().length()));
		needsSync = true;
		if (getOwner() instanceof ServerPlayer owner) {
			Moira.orbBounced(owner, this);
		} else if (enemyMoira() instanceof EnemyMoira mob) {
			mob.orbHeard(this, false);
		}
	}

	/** Through barriers (W Moira: "it pierces barriers, but it does not target enemies or allies through them": Moira.orbTick). */
	@Override
	public boolean passesBarriers() {
		return true;
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide() && getOwner() instanceof ServerPlayer owner) {
			Moira.orbGone(owner, this);
		} else if (!level().isClientSide() && enemyMoira() instanceof EnemyMoira mob) {
			mob.orbHeard(this, true);
		}
		super.remove(reason);
	}
}
