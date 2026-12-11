package dev.overcraft.hero;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How fast heroes' hits wear armour out (#202: an enemy Moira's beam). Minecraft takes at least 1 durability off every piece for every hit, however
 * small, and leaves half a second between two hits. Overcraft's hits have no such gap (Combat.deal), so a beam's 20 small hits a second wore
 * armour ten times as fast as a monster hitting as often as Minecraft lets it. Here it wears at most once in that half second, by
 * all the damage since the last time: Minecraft's own pace, and a big hit still costs a quarter of its damage.
 */
public final class ArmorWear {
	private ArmorWear() {
	}

	/** Minecraft's gap between two hits, ticks (LivingEntity.hurtServer: the second half of its 20-tick invulnerability lets hits through). */
	static final int GAP = 10;

	/** When it last wore, and the damage since. */
	private record Worn(long at, float since) {
	}

	private static final Map<LivingEntity, Worn> WORN = new WeakHashMap<>();

	/** The damage its armour wears by for a hero's hit of {@code damage} now (Minecraft's units): 0 inside the gap. */
	public static float due(LivingEntity entity, float damage) {
		if (Combat.devFixOff || damage <= 0) {
			return damage;
		}
		long now = entity.level().getGameTime();
		Worn worn = WORN.get(entity);
		float sum = worn == null ? damage : damage + worn.since;
		boolean due = due(worn == null ? Long.MIN_VALUE : worn.at, now);
		WORN.put(entity, new Worn(due ? now : worn.at, due ? 0 : sum));
		return due ? sum : 0;
	}

	/** Whether armour that last wore at {@code last} (Long.MIN_VALUE: never) wears again at {@code now}. A clock set back counts as long ago. */
	static boolean due(long last, long now) {
		return last == Long.MIN_VALUE || now < last || now - last >= GAP;
	}
}
