package dev.overcraft.entity.enemy;

import dev.overcraft.Overcraft;
import dev.overcraft.Ow;
import dev.overcraft.entity.SonicEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.Sleep;
import dev.overcraft.sombra.Hack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static dev.overcraft.lucio.LucioStats.AMP_AMMO;
import static dev.overcraft.lucio.LucioStats.AMP_CRIT;
import static dev.overcraft.lucio.LucioStats.AMP_DAMAGE;
import static dev.overcraft.lucio.LucioStats.AMP_KNOCKBACK;
import static dev.overcraft.lucio.LucioStats.AMP_PER_VOLLEY;
import static dev.overcraft.lucio.LucioStats.AMP_RELOAD;
import static dev.overcraft.lucio.LucioStats.AMP_SHOT_GAP;
import static dev.overcraft.lucio.LucioStats.AMP_SPEED;
import static dev.overcraft.lucio.LucioStats.AMP_VOLLEY_TIME;
import static dev.overcraft.lucio.LucioStats.HEALTH;
import static dev.overcraft.lucio.LucioStats.HEAL_SONG;
import static dev.overcraft.lucio.LucioStats.HEAL_SONG_SELF;
import static dev.overcraft.lucio.LucioStats.SONG_RADIUS;
import static dev.overcraft.lucio.LucioStats.SONG_TICKS;
import static dev.overcraft.lucio.LucioStats.WAVE_COOLDOWN;
import static dev.overcraft.lucio.LucioStats.WAVE_DAMAGE;
import static dev.overcraft.lucio.LucioStats.WAVE_HALF_ANGLE;
import static dev.overcraft.lucio.LucioStats.WAVE_KNOCKBACK;
import static dev.overcraft.lucio.LucioStats.WAVE_LOCKOUT;
import static dev.overcraft.lucio.LucioStats.WAVE_RANGE;
import static dev.overcraft.lucio.LucioStats.WAVE_RECOVERY;

/**
 * Enemy Lúcio (#202): his Sonic Amplifier's volleys of four (his own SonicEntity: 22 a round, x2 on the head, 50 m/s, its small push;
 * 0.935 s a volley and a pause on top (ours), 20 rounds and his 1.5 s reload: LucioStats), Soundwave on whoever comes close, on its 5 s,
 * and Healing Boost playing while he fights: every monster he can see within 12 m, and himself, healed at EnemyHeroStats.HEAL_SHARE
 * of the song. No Crossfade, Amp It Up, wall ride or Sound Barrier. Drops slime balls (ours).
 */
public class EnemyLucio extends EnemyHeroEntity {
	/** What he keeps from a target, m (ours). */
	private static final double NEAR = 3, FAR = 12;
	/** He booms a target this near, m (ours: inside the wave's 7, so it lands, and past a sword's 3). */
	private static final double WAVE_AT = 5;
	/** Soundwave's way: so much of his aim and so much up, scaled to WAVE_KNOCKBACK (the wiki's 13.73 and 10.15: Lucio.soundwave). */
	private static final double WAVE_OUT = 13.73, WAVE_UP = 10.15;
	/** HeroManager.SONG's Healing Boost. */
	private static final int SONG_HEAL = 1;
	/** His song stops this many ticks after his last tick of fighting (ours). */
	private static final int SONG_AFTER = 2;

	private int ammo = AMP_AMMO;
	private double gap;
	private int volleyLeft;
	private int wait;
	private int reload = -1;
	private int waveCooldown;
	private int sinceFight = SONG_AFTER + 1;

	public EnemyLucio(EntityType<? extends EnemyLucio> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.LUCIO;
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
		return Items.SLIME_BALL;
	}

	/** (His sounds have no lookup by name of their own: OcSounds registers them as "lucio." + name.) */
	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(n -> BuiltInRegistries.SOUND_EVENT.getValue(Overcraft.id("lucio." + n)), name);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			return;
		}
		if (wait > 0) {
			wait--;
		}
		if (waveCooldown > 0) {
			waveCooldown--;
		}
		if (reload >= 0 && ++reload >= Ow.ticks(AMP_RELOAD)) {
			reload = -1;
			ammo = AMP_AMMO;
		}
		sinceFight = Math.min(SONG_AFTER + 1, sinceFight + 1);
		int song = sinceFight <= SONG_AFTER && isAlive() && !Sleep.aiHeld(this) ? SONG_HEAL : 0;
		if (getAttachedOrElse(HeroManager.SONG, 0) != song) {
			// heard at him by every client (LucioMusic)
			setAttached(HeroManager.SONG, song);
		}
	}

	@Override
	protected void targetChanged() {
		volleyLeft = 0;
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		sinceFight = 0;
		if (tickCount % SONG_TICKS == 0) {
			song(level);
		}
		if (sees && distance <= WAVE_AT && waveCooldown <= 0 && !Hack.silenced(this)) {
			soundwave(level, target);
			return;
		}
		if (volleyLeft > 0) {
			// 0.125 s apart (AMP_SHOT_GAP: 2.5 ticks, the fraction kept)
			if (--gap < 1) {
				round(level, target);
				gap += 20 * AMP_SHOT_GAP;
			}
			return;
		}
		if (reload >= 0) {
			return;
		}
		if (ammo <= 0) {
			reload = 0;
			Combat.animate(this, "reload");
			play(level, "amp.reload", position(), 16);
			return;
		}
		if (wait > 0 || !sees) {
			return;
		}
		volleyLeft = Math.min(AMP_PER_VOLLEY, ammo);
		Combat.animate(this, "fire");
		play(level, "amp.fire", getEyePosition(), 16);
		round(level, target);
		gap = 20 * AMP_SHOT_GAP;
		wait = Ow.ticks(AMP_VOLLEY_TIME) + pause();
	}

	/** One round, from a little under his eyes as his own (Lucio.fire). */
	private void round(ServerLevel level, LivingEntity target) {
		volleyLeft--;
		ammo--;
		Vec3 from = getEyePosition().add(0, -0.1, 0);
		SonicEntity round = new SonicEntity(this, level);
		round.launch(from, dev.overcraft.sombra.Sombra.cone(bodyOf(target).subtract(from).normalize(), spread(0), random), Ow.speed(AMP_SPEED));
		level.addFreshEntity(round);
	}

	/** One of his rounds hit {@code entity} at {@code at} (SonicEntity): 22, x2 on the head, and its small push along its flight. */
	public void roundHit(SonicEntity round, Entity entity, Vec3 at) {
		if (!(round.level() instanceof ServerLevel level)) {
			return;
		}
		if (entity instanceof LivingEntity target && target.isAlive() && Allies.canHurt(this, target)) {
			boolean crit = Headshot.crossed(target, at, round.getDeltaMovement(), round.hitRadius());
			deal(target, shotSource(round), AMP_DAMAGE * (crit ? AMP_CRIT : 1), Blow.weapon(crit));
			if (target.isAlive()) {
				Vec3 push = round.getDeltaMovement().normalize().scale(Ow.speed(AMP_KNOCKBACK));
				Combat.push(target, new Vec3(push.x, 0, push.z), this, Blow.WEAPON.by(hero()));
			}
		}
		Effects.play(level, "sonic_hit_entity", at, this);
	}

	/** Soundwave (Lucio.soundwave, without its perk): 45 and the push to everyone in a 7 m arc toward {@code target}, rooted 0.45 s. */
	private void soundwave(ServerLevel level, LivingEntity target) {
		Vec3 eye = getEyePosition();
		Vec3 look = bodyOf(target).subtract(eye).normalize();
		Blow blow = Blow.ability("soundwave");
		double cosLimit = Math.cos(Math.toRadians(WAVE_HALF_ANGLE));
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(WAVE_RANGE))) {
			if (e == this || !e.isAlive() || !Allies.areaHits(this, e)) {
				continue;
			}
			Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
			if (to.length() > WAVE_RANGE + e.getBbWidth() / 2 || to.normalize().dot(look) < cosLimit || !getSensing().hasLineOfSight(e)) {
				continue;
			}
			deal(e, shotSource(this), WAVE_DAMAGE, blow);
			// a barrier in the way takes the wave whole: no push, no lockout behind it
			if (e.isAlive() && !dev.overcraft.brigitte.Barrier.shields(e, this)) {
				Vec3 push = look.scale(WAVE_OUT).add(0, WAVE_UP, 0).normalize().scale(Ow.speed(WAVE_KNOCKBACK));
				Combat.launch(e, push, this, blow.by(hero()));
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Ow.ticks(WAVE_LOCKOUT), 9, false, false));
			}
		}
		waveCooldown = Ow.ticks(WAVE_COOLDOWN);
		volleyLeft = 0;
		wait = Math.max(wait, Ow.ticks(WAVE_RECOVERY));
		Effects.play(level, "soundwave", eye, look, this, 0, this);
		Combat.animate(this, "soundwave");
		play(level, "soundwave", eye, 16);
	}

	/** Healing Boost, every 0.2 s: the hurt monsters in its 12 m he can see, and himself. */
	private void song(ServerLevel level) {
		double seconds = SONG_TICKS / 20.0;
		if (getHealth() < getMaxHealth()) {
			mend(this, HEAL_SONG_SELF * seconds);
		}
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SONG_RADIUS), e -> e != this && e.isAlive()
			&& e instanceof Enemy && !(e instanceof Player) && e.getHealth() < e.getMaxHealth() && e.distanceTo(this) <= SONG_RADIUS)) {
			if (getSensing().hasLineOfSight(e)) {
				mend(e, HEAL_SONG * seconds);
			}
		}
	}
}
