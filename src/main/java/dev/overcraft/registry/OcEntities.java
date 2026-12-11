package dev.overcraft.registry;

import dev.overcraft.Overcraft;
import dev.overcraft.entity.KitsuneEntity;
import dev.overcraft.entity.KunaiEntity;
import dev.overcraft.entity.OfudaEntity;
import dev.overcraft.entity.SonicEntity;
import dev.overcraft.entity.SuzuEntity;
import dev.overcraft.kiriko.KirikoStats;
import dev.overcraft.lucio.LucioStats;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class OcEntities {
	public static final EntityType<KunaiEntity> KUNAI = register("kunai", EntityType.Builder.<KunaiEntity>of(KunaiEntity::new, MobCategory.MISC)
		.noLootTable().sized((float) KirikoStats.KUNAI_RADIUS * 2, (float) KirikoStats.KUNAI_RADIUS * 2).clientTrackingRange(8).updateInterval(1));
	public static final EntityType<OfudaEntity> OFUDA = register("ofuda", EntityType.Builder.<OfudaEntity>of(OfudaEntity::new, MobCategory.MISC)
		.noLootTable().sized((float) KirikoStats.OFUDA_RADIUS * 2, (float) KirikoStats.OFUDA_RADIUS * 2).clientTrackingRange(8).updateInterval(1));
	public static final EntityType<SuzuEntity> SUZU = register("suzu", EntityType.Builder.<SuzuEntity>of(SuzuEntity::new, MobCategory.MISC)
		.noLootTable().sized((float) KirikoStats.SUZU_PROJECTILE_RADIUS * 2, (float) KirikoStats.SUZU_PROJECTILE_RADIUS * 2)
		.clientTrackingRange(8).updateInterval(1));
	public static final EntityType<SonicEntity> SONIC = register("sonic", EntityType.Builder.<SonicEntity>of(SonicEntity::new, MobCategory.MISC)
		.noLootTable().sized((float) LucioStats.AMP_RADIUS * 2, (float) LucioStats.AMP_RADIUS * 2).clientTrackingRange(8).updateInterval(1));
	public static final EntityType<dev.overcraft.entity.PawEntity> PAW = register("paw", EntityType.Builder.<dev.overcraft.entity.PawEntity>of(
		dev.overcraft.entity.PawEntity::new, MobCategory.MISC).noLootTable().noSave()
		.sized((float) dev.overcraft.jetpackcat.JetpackCatStats.CENTRE_RADIUS * 2, (float) dev.overcraft.jetpackcat.JetpackCatStats.CENTRE_RADIUS * 2)
		.clientTrackingRange(8).updateInterval(1));
	public static final EntityType<dev.overcraft.entity.BlasterShotEntity> BLASTER_SHOT = register("blaster_shot",
		EntityType.Builder.<dev.overcraft.entity.BlasterShotEntity>of(dev.overcraft.entity.BlasterShotEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.mercy.MercyStats.BLASTER_RADIUS * 2, (float) dev.overcraft.mercy.MercyStats.BLASTER_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	// Sojourn's Railgun rounds (not saved: 10 s of flight)
	public static final EntityType<dev.overcraft.entity.RailgunShotEntity> RAILGUN_SHOT = register("railgun_shot",
		EntityType.Builder.<dev.overcraft.entity.RailgunShotEntity>of(dev.overcraft.entity.RailgunShotEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.sojourn.SojournStats.RAILGUN_RADIUS * 2, (float) dev.overcraft.sojourn.SojournStats.RAILGUN_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	// Sojourn's Disruptor Shot in flight (not saved: 0.75 s)
	public static final EntityType<dev.overcraft.entity.DisruptorShotEntity> DISRUPTOR_SHOT = register("disruptor_shot",
		EntityType.Builder.<dev.overcraft.entity.DisruptorShotEntity>of(dev.overcraft.entity.DisruptorShotEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.sojourn.SojournStats.DISRUPTOR_SIZE * 2, (float) dev.overcraft.sojourn.SojournStats.DISRUPTOR_SIZE * 2)
			.clientTrackingRange(8).updateInterval(1));
	// Lifeweaver's: Healing Blossom and Thorn Volley; the thrown platform and seed; the platform, the seed on the ground and
	// the tree (none saved: they're his while he's here)
	public static final EntityType<dev.overcraft.entity.BlossomEntity> BLOSSOM = register("blossom",
		EntityType.Builder.<dev.overcraft.entity.BlossomEntity>of(dev.overcraft.entity.BlossomEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.lifeweaver.LifeweaverStats.BLOSSOM_RADIUS * 2, (float) dev.overcraft.lifeweaver.LifeweaverStats.BLOSSOM_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	public static final EntityType<dev.overcraft.entity.ThornEntity> THORN = register("thorn",
		EntityType.Builder.<dev.overcraft.entity.ThornEntity>of(dev.overcraft.entity.ThornEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.lifeweaver.LifeweaverStats.THORN_RADIUS * 2, (float) dev.overcraft.lifeweaver.LifeweaverStats.THORN_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Ana's unscoped Biotic Rifle dart (15B7): its box is its enemy radius, 0.15 m (the ally one is its own sweep). */
	public static final EntityType<dev.overcraft.entity.AnaDartEntity> ANA_DART = register("ana_dart",
		EntityType.Builder.<dev.overcraft.entity.AnaDartEntity>of(dev.overcraft.entity.AnaDartEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.ana.AnaStats.DART_RADIUS_ENEMY * 2, (float) dev.overcraft.ana.AnaStats.DART_RADIUS_ENEMY * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Ana's Sleep Dart (15E8): 0.2 m. */
	public static final EntityType<dev.overcraft.entity.SleepDartEntity> SLEEP_DART = register("sleep_dart",
		EntityType.Builder.<dev.overcraft.entity.SleepDartEntity>of(dev.overcraft.entity.SleepDartEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.ana.AnaStats.SLEEP_DART_RADIUS * 2, (float) dev.overcraft.ana.AnaStats.SLEEP_DART_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Ana's Biotic Grenade (0B97): its box its contact radius, 0.275 m. */
	public static final EntityType<dev.overcraft.entity.BioticGrenadeEntity> BIOTIC_GRENADE = register("biotic_grenade",
		EntityType.Builder.<dev.overcraft.entity.BioticGrenadeEntity>of(dev.overcraft.entity.BioticGrenadeEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.ana.AnaStats.GRENADE_RADIUS_CONTACT * 2, (float) dev.overcraft.ana.AnaStats.GRENADE_RADIUS_CONTACT * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Sombra's Translocator beacon (1575): thin (0.01 m in the data; ours a little more, to be shot). */
	public static final EntityType<dev.overcraft.entity.TranslocatorEntity> TRANSLOCATOR = register("translocator",
		EntityType.Builder.<dev.overcraft.entity.TranslocatorEntity>of(dev.overcraft.entity.TranslocatorEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.2f, 0.2f).clientTrackingRange(10).updateInterval(1));
	/** Sombra's Cyberspace (7763): 0.3 m. */
	public static final EntityType<dev.overcraft.entity.CyberspaceEntity> CYBERSPACE = register("cyberspace",
		EntityType.Builder.<dev.overcraft.entity.CyberspaceEntity>of(dev.overcraft.entity.CyberspaceEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.6f, 0.6f).clientTrackingRange(10).updateInterval(1));
	public static final EntityType<dev.overcraft.entity.PetalThrowEntity> PETAL_THROW = register("petal_throw",
		EntityType.Builder.<dev.overcraft.entity.PetalThrowEntity>of(dev.overcraft.entity.PetalThrowEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.lifeweaver.LifeweaverStats.PLATFORM_THROW_RADIUS * 2, (float) dev.overcraft.lifeweaver.LifeweaverStats.PLATFORM_THROW_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	public static final EntityType<dev.overcraft.entity.PetalPlatformEntity> PETAL_PLATFORM = register("petal_platform",
		EntityType.Builder.<dev.overcraft.entity.PetalPlatformEntity>of(dev.overcraft.entity.PetalPlatformEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.lifeweaver.LifeweaverStats.PLATFORM_RADIUS * 2, (float) dev.overcraft.lifeweaver.LifeweaverStats.PLATFORM_THICKNESS)
			.clientTrackingRange(10).updateInterval(1));
	/** A spray on a wall (#41): saved with its chunk (it lasts), drawn by the client from the local pack. */
	public static final EntityType<dev.overcraft.entity.SprayEntity> SPRAY = register("spray",
		EntityType.Builder.<dev.overcraft.entity.SprayEntity>of(dev.overcraft.entity.SprayEntity::new, MobCategory.MISC)
			.noLootTable().sized(0.1f, 0.1f).clientTrackingRange(8).updateInterval(20));
	public static final EntityType<dev.overcraft.entity.SeedEntity> SEED = register("seed",
		EntityType.Builder.<dev.overcraft.entity.SeedEntity>of(dev.overcraft.entity.SeedEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(2));
	public static final EntityType<dev.overcraft.entity.TreeOfLifeEntity> TREE_OF_LIFE = register("tree_of_life",
		EntityType.Builder.<dev.overcraft.entity.TreeOfLifeEntity>of(dev.overcraft.entity.TreeOfLifeEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.lifeweaver.LifeweaverStats.TRUNK_RADIUS * 2, (float) dev.overcraft.lifeweaver.LifeweaverStats.TRUNK_HEIGHT)
			.clientTrackingRange(10).updateInterval(2));
	/** Sigma's Hyperspheres (2D35 / 32B4): 0.32 m (not saved: 0.43 s of flight). */
	public static final EntityType<dev.overcraft.entity.HypersphereEntity> HYPERSPHERE = register("hypersphere",
		EntityType.Builder.<dev.overcraft.entity.HypersphereEntity>of(dev.overcraft.entity.HypersphereEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.sigma.SigmaStats.SPHERE_SIZE, (float) dev.overcraft.sigma.SigmaStats.SPHERE_SIZE)
			.clientTrackingRange(8).updateInterval(1));
	/**
	 * Sigma's Experimental Barrier (pet 2D25): its box only a thin post at its middle (no one bumps into it; what it stops
	 * is its own shape: dev.overcraft.hero.Barriers), not saved.
	 */
	public static final EntityType<dev.overcraft.entity.SigmaBarrierEntity> SIGMA_BARRIER = register("sigma_barrier",
		EntityType.Builder.<dev.overcraft.entity.SigmaBarrierEntity>of(dev.overcraft.entity.SigmaBarrierEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.5f, (float) dev.overcraft.sigma.SigmaStats.BARRIER_HEIGHT)
			.clientTrackingRange(10).updateInterval(1));
	/** Sigma's Accretion rock (18B7): 0.3 m against blocks (the box), 0.9 m against creatures (its hit radius), not saved. */
	public static final EntityType<dev.overcraft.entity.AccretionEntity> ACCRETION = register("accretion",
		EntityType.Builder.<dev.overcraft.entity.AccretionEntity>of(dev.overcraft.entity.AccretionEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.sigma.SigmaStats.ROCK_BLOCK_SIZE, (float) dev.overcraft.sigma.SigmaStats.ROCK_BLOCK_SIZE)
			.clientTrackingRange(8).updateInterval(1));
	/** D.Va's MEKA while nobody drives it (pet 0407): its mover's 1.4 x 2.3 m, not saved. */
	public static final EntityType<dev.overcraft.entity.DvaMechEntity> DVA_MECH = register("dva_mech",
		EntityType.Builder.<dev.overcraft.entity.DvaMechEntity>of(dev.overcraft.entity.DvaMechEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(dev.overcraft.dva.DvaStats.MECH_WIDTH, dev.overcraft.dva.DvaStats.MECH_HEIGHT)
			.clientTrackingRange(10).updateInterval(1));
	/** D.Va's Micro Missiles (1E8A): 0.175 m (not saved: 2 s of flight). */
	public static final EntityType<dev.overcraft.entity.DvaMissileEntity> DVA_MISSILE = register("dva_missile",
		EntityType.Builder.<dev.overcraft.entity.DvaMissileEntity>of(dev.overcraft.entity.DvaMissileEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.dva.DvaStats.MISSILES_RADIUS * 2, (float) dev.overcraft.dva.DvaStats.MISSILES_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Pharah's rockets, Barrage's, Rocket Salvo's and Concussive Blast (pharah-map.md): 0.32 m at most (not saved: 5-10 s of flight). */
	public static final EntityType<dev.overcraft.entity.PharahRocketEntity> PHARAH_ROCKET = register("pharah_rocket",
		EntityType.Builder.<dev.overcraft.entity.PharahRocketEntity>of(dev.overcraft.entity.PharahRocketEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.pharah.PharahStats.ROCKET_RADIUS * 2, (float) dev.overcraft.pharah.PharahStats.ROCKET_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Tracer's Pulse Bomb (0045): 0.22 m (not saved: a 1 s fuse, 99 s unstuck). */
	public static final EntityType<dev.overcraft.entity.PulseBombEntity> PULSE_BOMB = register("pulse_bomb",
		EntityType.Builder.<dev.overcraft.entity.PulseBombEntity>of(dev.overcraft.entity.PulseBombEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.tracer.TracerStats.BOMB_RADIUS * 2, (float) dev.overcraft.tracer.TracerStats.BOMB_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Cassidy's Flashbang (037D): 0.2 m (not saved: it goes off within 7 m). */
	public static final EntityType<dev.overcraft.entity.FlashbangEntity> FLASHBANG = register("flashbang",
		EntityType.Builder.<dev.overcraft.entity.FlashbangEntity>of(dev.overcraft.entity.FlashbangEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.cassidy.CassidyStats.FLASH_RADIUS * 2, (float) dev.overcraft.cassidy.CassidyStats.FLASH_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Junkrat's frag (0385) and Total Mayhem bombs (0515): 0.32 m against blocks (D 28ED + 28A4; not saved: 4.5 s at most). */
	public static final EntityType<dev.overcraft.entity.FragEntity> FRAG = register("junkrat_frag",
		EntityType.Builder.<dev.overcraft.entity.FragEntity>of(dev.overcraft.entity.FragEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.32f, 0.32f).clientTrackingRange(8).updateInterval(1));
	/**
	 * His Concussion Mine (0F9B): 0.4 m. Saved with its chunk (found playing, J5e: dead, he no longer kept the chunk loaded, it
	 * unloaded a second after his death and a mine that isn't saved was gone); it goes with him for good (Junkrat.clearWorld).
	 */
	public static final EntityType<dev.overcraft.entity.ConcussionMineEntity> CONCUSSION_MINE = register("concussion_mine",
		EntityType.Builder.<dev.overcraft.entity.ConcussionMineEntity>of(dev.overcraft.entity.ConcussionMineEntity::new, MobCategory.MISC)
			.noLootTable().sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(1));
	/** His Steel Trap (11A9 / 103A): 0.6 m. Saved with its chunk, as the mine. */
	public static final EntityType<dev.overcraft.entity.SteelTrapEntity> STEEL_TRAP = register("steel_trap",
		EntityType.Builder.<dev.overcraft.entity.SteelTrapEntity>of(dev.overcraft.entity.SteelTrapEntity::new, MobCategory.MISC)
			.noLootTable().sized(0.6f, 0.3f).clientTrackingRange(8).updateInterval(1));
	/** His RIP-Tire (039C): 0.9 m across, 0.8 m tall (not saved: 10 s). */
	public static final EntityType<dev.overcraft.entity.RipTireEntity> RIP_TIRE = register("rip_tire",
		EntityType.Builder.<dev.overcraft.entity.RipTireEntity>of(dev.overcraft.entity.RipTireEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized((float) dev.overcraft.junkrat.JunkratStats.TIRE_WIDTH, (float) dev.overcraft.junkrat.JunkratStats.TIRE_HEIGHT)
			.clientTrackingRange(10).updateInterval(1));
	/** Illari's Healing Pylon (thrown 4B4A, set 4BCA): 0.4 m round, 0.8 m tall (ours, by its model; not saved). */
	public static final EntityType<dev.overcraft.entity.HealingPylonEntity> HEALING_PYLON = register("healing_pylon",
		EntityType.Builder.<dev.overcraft.entity.HealingPylonEntity>of(dev.overcraft.entity.HealingPylonEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.4f, 0.8f).clientTrackingRange(8).updateInterval(1));
	/** Her Captive Sun ball (4AC0): 0.45 m (D 293D; not saved: 10 s). */
	public static final EntityType<dev.overcraft.entity.CaptiveSunEntity> CAPTIVE_SUN = register("captive_sun",
		EntityType.Builder.<dev.overcraft.entity.CaptiveSunEntity>of(dev.overcraft.entity.CaptiveSunEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.45f, 0.45f).clientTrackingRange(10).updateInterval(1));
	/** The pilot's Light Gun rounds (1000): 0.275 m (not saved: 5 s of flight). */
	public static final EntityType<dev.overcraft.entity.LightGunShotEntity> LIGHT_GUN_SHOT = register("light_gun_shot",
		EntityType.Builder.<dev.overcraft.entity.LightGunShotEntity>of(dev.overcraft.entity.LightGunShotEntity::new, MobCategory.MISC)
			.noLootTable().noSave()
			.sized((float) dev.overcraft.dva.DvaStats.LIGHT_GUN_RADIUS * 2, (float) dev.overcraft.dva.DvaStats.LIGHT_GUN_RADIUS * 2)
			.clientTrackingRange(8).updateInterval(1));
	/** Ashe's Dynamite (2533): 0.1 m round (D 28C8), drawn 0.25 m for its model (not saved: 2 s on the ground). */
	public static final EntityType<dev.overcraft.entity.DynamiteEntity> DYNAMITE = register("dynamite",
		EntityType.Builder.<dev.overcraft.entity.DynamiteEntity>of(dev.overcraft.entity.DynamiteEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.25f, 0.25f).clientTrackingRange(10).updateInterval(1));
	/** Her B.O.B. (25C3): 2.3 m tall, 0.7 m round (D mover) as Minecraft's 1.4 x 2.3 box (not saved: 15 s). */
	public static final EntityType<dev.overcraft.entity.BobEntity> BOB = register("bob",
		EntityType.Builder.<dev.overcraft.entity.BobEntity>of(dev.overcraft.entity.BobEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized((float) (dev.overcraft.ashe.AsheStats.BOB_RADIUS * 2), (float) dev.overcraft.ashe.AsheStats.BOB_HEIGHT)
			.clientTrackingRange(10).updateInterval(1));
	/** Widowmaker's Venom Mine (00AF / 00AE): 0.2 m (D volley #21), drawn 0.3 m for its model; kept with its chunk. */
	public static final EntityType<dev.overcraft.entity.VenomMineEntity> VENOM_MINE = register("venom_mine",
		EntityType.Builder.<dev.overcraft.entity.VenomMineEntity>of(dev.overcraft.entity.VenomMineEntity::new, MobCategory.MISC)
			.noLootTable().sized(0.3f, 0.3f).clientTrackingRange(10).updateInterval(1));
	/** Her grappling claw (00D3): 0.2 m against blocks (ours; not saved: under 2 s out). */
	public static final EntityType<dev.overcraft.entity.GrappleHookEntity> GRAPPLE_HOOK = register("grapple_hook",
		EntityType.Builder.<dev.overcraft.entity.GrappleHookEntity>of(dev.overcraft.entity.GrappleHookEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.2f, 0.2f).clientTrackingRange(10).updateInterval(1));
	/** Torbjörn's rivets (2A66): 0.175 m (D 290D + the global 0.075); his alt's pellets (13ED): 0.1 m against blocks (not saved). */
	public static final EntityType<dev.overcraft.entity.RivetEntity> RIVET = register("rivet",
		EntityType.Builder.<dev.overcraft.entity.RivetEntity>of(dev.overcraft.entity.RivetEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.2f, 0.2f).clientTrackingRange(8).updateInterval(1));
	public static final EntityType<dev.overcraft.entity.RivetEntity> TORBJORN_PELLET = register("torbjorn_pellet",
		EntityType.Builder.<dev.overcraft.entity.RivetEntity>of(dev.overcraft.entity.RivetEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.1f, 0.1f).clientTrackingRange(8).updateInterval(1));
	/** His Molten Core's slag (2902): 0.2 m (D 290E; not saved: 10 s). */
	public static final EntityType<dev.overcraft.entity.SlagEntity> SLAG = register("slag",
		EntityType.Builder.<dev.overcraft.entity.SlagEntity>of(dev.overcraft.entity.SlagEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(1));
	/** His turret (28B7): 1 m across and tall (its mover), a creature; saved with its chunk (TurretEntity). */
	public static final EntityType<dev.overcraft.entity.TurretEntity> TURRET = register("turret",
		EntityType.Builder.<dev.overcraft.entity.TurretEntity>of(dev.overcraft.entity.TurretEntity::new, MobCategory.MISC)
			.noLootTable().sized(dev.overcraft.torbjorn.TorbjornStats.TURRET_WIDTH, dev.overcraft.torbjorn.TorbjornStats.TURRET_HEIGHT)
			.clientTrackingRange(10).updateInterval(1));
	public static final EntityType<KitsuneEntity> KITSUNE = register("kitsune", EntityType.Builder.<KitsuneEntity>of(KitsuneEntity::new, MobCategory.MISC)
		.noLootTable().noSave().sized(0.8f, 0.8f).clientTrackingRange(8).updateInterval(1));

	/**
	 * Gone on Peaceful, as a zombie is (notInPeaceful: Mob.checkDespawn; the critique of #46, reproduced: a Junkrat stayed and
	 * kept hurting a villager after the switch).
	 * The enemy heroes at night (#46, entity.enemy): monsters, a player's 0.6 x 1.8 box (ours: their models stand about a player's
	 * height), their drops their own (EnemyHeroEntity.dropCustomDeathLoot). /summon overcraft:enemy_tracer (and _cassidy, _junkrat,
	 * _pharah) brings one.
	 */
	public static final EntityType<dev.overcraft.entity.enemy.EnemyTracer> ENEMY_TRACER = register("enemy_tracer",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyTracer>of(dev.overcraft.entity.enemy.EnemyTracer::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyCassidy> ENEMY_CASSIDY = register("enemy_cassidy",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyCassidy>of(dev.overcraft.entity.enemy.EnemyCassidy::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyJunkrat> ENEMY_JUNKRAT = register("enemy_junkrat",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyJunkrat>of(dev.overcraft.entity.enemy.EnemyJunkrat::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyPharah> ENEMY_PHARAH = register("enemy_pharah",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyPharah>of(dev.overcraft.entity.enemy.EnemyPharah::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	/** Batch 2 (#46): /summon overcraft:enemy_ashe (and _sojourn, _torbjorn, _widowmaker). */
	public static final EntityType<dev.overcraft.entity.enemy.EnemyAshe> ENEMY_ASHE = register("enemy_ashe",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyAshe>of(dev.overcraft.entity.enemy.EnemyAshe::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemySojourn> ENEMY_SOJOURN = register("enemy_sojourn",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemySojourn>of(dev.overcraft.entity.enemy.EnemySojourn::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyTorbjorn> ENEMY_TORBJORN = register("enemy_torbjorn",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyTorbjorn>of(dev.overcraft.entity.enemy.EnemyTorbjorn::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyWidowmaker> ENEMY_WIDOWMAKER = register("enemy_widowmaker",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyWidowmaker>of(dev.overcraft.entity.enemy.EnemyWidowmaker::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	/** The rest (#202): every other hero, D.Va's MEKA and Sigma in their own boxes (HeroBody). */
	public static final EntityType<dev.overcraft.entity.enemy.EnemyDva> ENEMY_DVA = register("enemy_dva",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyDva>of(dev.overcraft.entity.enemy.EnemyDva::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(dev.overcraft.dva.DvaStats.MECH_WIDTH, dev.overcraft.dva.DvaStats.MECH_HEIGHT).eyeHeight(dev.overcraft.dva.DvaStats.MECH_EYE).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemySigma> ENEMY_SIGMA = register("enemy_sigma",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemySigma>of(dev.overcraft.entity.enemy.EnemySigma::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(1.4f, 2.5f).eyeHeight(2.06f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyKiriko> ENEMY_KIRIKO = register("enemy_kiriko",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyKiriko>of(dev.overcraft.entity.enemy.EnemyKiriko::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyLucio> ENEMY_LUCIO = register("enemy_lucio",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyLucio>of(dev.overcraft.entity.enemy.EnemyLucio::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyJetpackCat> ENEMY_JETPACK_CAT = register("enemy_jetpack_cat",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyJetpackCat>of(dev.overcraft.entity.enemy.EnemyJetpackCat::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyMercy> ENEMY_MERCY = register("enemy_mercy",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyMercy>of(dev.overcraft.entity.enemy.EnemyMercy::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyLifeweaver> ENEMY_LIFEWEAVER = register("enemy_lifeweaver",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyLifeweaver>of(dev.overcraft.entity.enemy.EnemyLifeweaver::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyAna> ENEMY_ANA = register("enemy_ana",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyAna>of(dev.overcraft.entity.enemy.EnemyAna::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyIllari> ENEMY_ILLARI = register("enemy_illari",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyIllari>of(dev.overcraft.entity.enemy.EnemyIllari::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemySombra> ENEMY_SOMBRA = register("enemy_sombra",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemySombra>of(dev.overcraft.entity.enemy.EnemySombra::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyBrigitte> ENEMY_BRIGITTE = register("enemy_brigitte",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyBrigitte>of(dev.overcraft.entity.enemy.EnemyBrigitte::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyMoira> ENEMY_MOIRA = register("enemy_moira",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyMoira>of(dev.overcraft.entity.enemy.EnemyMoira::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyJuno> ENEMY_JUNO = register("enemy_juno",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyJuno>of(dev.overcraft.entity.enemy.EnemyJuno::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	public static final EntityType<dev.overcraft.entity.enemy.EnemyDvaPilot> ENEMY_DVA_PILOT = register("enemy_dva_pilot",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyDvaPilot>of(dev.overcraft.entity.enemy.EnemyDvaPilot::new, MobCategory.MONSTER)
			.noLootTable().notInPeaceful().sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10));
	/** Every hero who can come at night (EnemyHeroSpawns), equally likely; D.Va comes in her MEKA. */
	public static final java.util.List<EntityType<? extends dev.overcraft.entity.enemy.EnemyHeroEntity>> ENEMY_HEROES = java.util.List.of(
		ENEMY_TRACER, ENEMY_CASSIDY, ENEMY_JUNKRAT, ENEMY_PHARAH, ENEMY_ASHE, ENEMY_SOJOURN, ENEMY_TORBJORN, ENEMY_WIDOWMAKER,
		ENEMY_DVA, ENEMY_SIGMA, ENEMY_KIRIKO, ENEMY_LUCIO, ENEMY_JETPACK_CAT, ENEMY_MERCY, ENEMY_LIFEWEAVER,
		ENEMY_ANA, ENEMY_ILLARI, ENEMY_SOMBRA, ENEMY_BRIGITTE, ENEMY_MOIRA, ENEMY_JUNO);
	/** Moira's Biotic Orb (1E60 / 1E61): 0.3 m (ours: no model), not saved (7 s of flight). */
	public static final EntityType<dev.overcraft.entity.BioticOrbEntity> BIOTIC_ORB = register("biotic_orb",
		EntityType.Builder.<dev.overcraft.entity.BioticOrbEntity>of(dev.overcraft.entity.BioticOrbEntity::new, MobCategory.MISC)
			.noLootTable().noSave().sized(dev.overcraft.moira.MoiraStats.ORB_SIZE, dev.overcraft.moira.MoiraStats.ORB_SIZE).clientTrackingRange(10).updateInterval(1));
	/** An enemy Torbjorn's turret (EnemyTurretEntity): his turret's box; MISC, so it isn't counted as a monster spawn. */
	public static final EntityType<dev.overcraft.entity.enemy.EnemyTurretEntity> ENEMY_TURRET = register("enemy_turret",
		EntityType.Builder.<dev.overcraft.entity.enemy.EnemyTurretEntity>of(dev.overcraft.entity.enemy.EnemyTurretEntity::new, MobCategory.MISC)
			.noLootTable().sized(dev.overcraft.torbjorn.TorbjornStats.TURRET_WIDTH, dev.overcraft.torbjorn.TorbjornStats.TURRET_HEIGHT)
			.clientTrackingRange(10).updateInterval(1));

	private OcEntities() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Overcraft.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void init() {
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(BOB, dev.overcraft.entity.BobEntity.attributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(TURRET,
			dev.overcraft.entity.TurretEntity.attributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_TRACER,
			dev.overcraft.entity.enemy.EnemyTracer.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_CASSIDY,
			dev.overcraft.entity.enemy.EnemyCassidy.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_JUNKRAT,
			dev.overcraft.entity.enemy.EnemyJunkrat.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_PHARAH,
			dev.overcraft.entity.enemy.EnemyPharah.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_ASHE, dev.overcraft.entity.enemy.EnemyAshe.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_SOJOURN, dev.overcraft.entity.enemy.EnemySojourn.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_TORBJORN, dev.overcraft.entity.enemy.EnemyTorbjorn.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_WIDOWMAKER, dev.overcraft.entity.enemy.EnemyWidowmaker.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_DVA, dev.overcraft.entity.enemy.EnemyDva.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_SIGMA, dev.overcraft.entity.enemy.EnemySigma.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_KIRIKO, dev.overcraft.entity.enemy.EnemyKiriko.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_LUCIO, dev.overcraft.entity.enemy.EnemyLucio.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_JETPACK_CAT, dev.overcraft.entity.enemy.EnemyJetpackCat.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_MERCY, dev.overcraft.entity.enemy.EnemyMercy.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_LIFEWEAVER, dev.overcraft.entity.enemy.EnemyLifeweaver.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_ANA, dev.overcraft.entity.enemy.EnemyAna.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_ILLARI, dev.overcraft.entity.enemy.EnemyIllari.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_SOMBRA, dev.overcraft.entity.enemy.EnemySombra.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_BRIGITTE, dev.overcraft.entity.enemy.EnemyBrigitte.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_MOIRA, dev.overcraft.entity.enemy.EnemyMoira.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_JUNO, dev.overcraft.entity.enemy.EnemyJuno.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_DVA_PILOT, dev.overcraft.entity.enemy.EnemyDvaPilot.createAttributes());
		net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ENEMY_TURRET, dev.overcraft.entity.TurretEntity.attributes());
		dev.overcraft.entity.enemy.EnemyHeroSpawns.init();
	}
}
