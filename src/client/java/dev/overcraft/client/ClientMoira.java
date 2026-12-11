package dev.overcraft.client;

import dev.overcraft.client.effect.MoiraFx;
import dev.overcraft.entity.BioticOrbEntity;
import dev.overcraft.entity.enemy.EnemyMoira;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.moira.Moira;
import dev.overcraft.moira.MoiraStats;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/** Moira on every client: her synced look (HeroManager.MOIRA_LOOK) into MoiraFx each tick, and who her orbs reach for their tendrils. */
public final class ClientMoira {
	private ClientMoira() {
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null) {
			MoiraLoops.clear(mc);
			return;
		}
		for (Entity e : mc.level.entitiesForRendering()) {
			// every player, and the enemy Moiras (#202): the mob carries the same look
			if (e instanceof Player || e instanceof EnemyMoira) {
				show(mc, (LivingEntity) e);
			}
		}
		MoiraLoops.sweep(mc);
	}

	private static void show(Minecraft mc, LivingEntity p) {
		Integer look = "moira".equals(p.getAttached(HeroManager.HERO)) ? p.getAttached(HeroManager.MOIRA_LOOK) : null;
		int l = look == null || !p.isAlive() ? 0 : look;
		boolean spray = (l & Moira.LOOK_SPRAY) != 0;
		MoiraFx.spray(p, p == mc.player ? ClientShots.moiraSpray(spray) : spray);
		MoiraFx.coalescence(p, (l & Moira.LOOK_ULT) != 0);
		int target = (l >>> Moira.LOOK_TARGET_SHIFT) - 1;
		Entity e = target >= 0 ? mc.level.getEntity(target) : null;
		MoiraFx.beam(p, e);
		MoiraLoops.follow(mc, p, l);
	}

	/**
	 * Who an orb's tendrils reach, as her client can tell (only the look: the server's Allies decides who is healed or hurt): the heal
	 * orb her and her hurt allies within 5 m, the damage orb her enemies within 4 m (Allies: anything not friendly, #190).
	 */
	public static List<LivingEntity> orbTargets(BioticOrbEntity orb) {
		List<LivingEntity> out = new ArrayList<>();
		boolean heal = orb.heal();
		double radius = heal ? MoiraStats.ORB_HEAL_RADIUS : MoiraStats.ORB_DAMAGE_RADIUS;
		var at = orb.getBoundingBox().getCenter();
		for (LivingEntity e : orb.level().getEntitiesOfClass(LivingEntity.class, orb.getBoundingBox().inflate(radius + 1))) {
			if (!e.isAlive() || e.isInvisible() || Math.sqrt(e.getBoundingBox().distanceToSqr(at)) > radius) {
				continue;
			}
			if (!(orb.getOwner() instanceof LivingEntity moira)) {
				break;
			}
			if (heal ? dev.overcraft.hero.Allies.isSelfOrAlly(moira, e) && e.getHealth() < e.getMaxHealth() : dev.overcraft.hero.Allies.isEnemy(moira, e)) {
				out.add(e);
			}
		}
		return out;
	}
}
