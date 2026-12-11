package dev.overcraft.hero;

import dev.overcraft.Overcraft;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/**
 * How hungry hero mode makes a player (owner, 2026-12-10: "right now you experience no hunger but that ended up being kinda busted. I
 * would like to be able to change that"). Minecraft charges for sprinting and nothing for walking, and a hero runs 5.5 m/s without ever
 * sprinting, so travel was free. Their running costs what Minecraft's sprint does, in the air too (Pharah, Jetpack Cat and Lúcio
 * would fly free), and the rule scales that and every other cost in hero mode.
 *
 * <p>Too hungry to sprint in Minecraft (3 bars or less) is too hungry for abilities (owner, the same day: "you shouldn't have your
 * abilities (still have like primary fire, just not suzu, blink, fade, etc)"): the abilities and the ultimate are off as they are for a
 * hacked hero (Hack.silenced asks here), weapons, quick melee, reload and passives stay. Hunger stops there ({@code FoodDataMixin}: it
 * was 4 bars, #43), so a hero still never starves.
 */
public final class HeroHunger {
	/** {@code /gamerule overcraft:hero_hunger}: percent of Minecraft's hunger in hero mode; 0 is none. 80 by default (owner: "Maybe 80% of the speed"). */
	public static final GameRule<Integer> HERO_HUNGER = GameRuleBuilder.forInteger(80).range(0, 1000).category(GameRuleCategory.PLAYER)
		.buildAndRegister(Overcraft.id("hero_hunger"));

	/** Minecraft's sprinting: exhaustion a metre (ServerPlayer.checkMovementStatistics); 4 take a point of saturation, then food. */
	private static final float SPRINT_EXHAUSTION = 0.1f;

	/** Minecraft lets nobody sprint at this many food points or fewer (FoodData.hasEnoughFood): 3 bars. */
	public static final int TOO_HUNGRY = 6;

	/** An ability begun within this of getting too hungry isn't cut short: the lock waits that long after its press (ours). */
	private static final int GRACE_TICKS = 200;

	/** On a player whose abilities are off for hunger: only their own client needs it, for the message and the crossed-out boxes. */
	public static final AttachmentType<Boolean> LOCKED = AttachmentRegistry.create(Overcraft.id("too_hungry"),
		builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));

	private HeroHunger() {
	}

	/** Registers the game rule at mod start (loading this class does). */
	public static void init() {
	}

	/** Whether this player is too hungry for abilities (either side). */
	public static boolean locked(@org.jspecify.annotations.Nullable Entity entity) {
		return entity instanceof Player player && player.getAttachedOrElse(LOCKED, false);
	}

	/** Each tick, before the kit's. {@code state.hungryAt}: when the lock comes, set once as they get too hungry, so more presses don't put it off. */
	public static void tick(ServerPlayer player, HeroState state) {
		autoEat(player, state);
		if (player.getFoodData().getFoodLevel() > TOO_HUNGRY || player.getAbilities().invulnerable || !HeroManager.heroMode(player)) {
			if (player.getFoodData().getFoodLevel() > TOO_HUNGRY) {
				state.hungryAt = -1;
			}
			if (locked(player)) {
				player.removeAttached(LOCKED);
			}
			return;
		}
		long now = player.level().getGameTime();
		if (state.hungryAt < 0) {
			state.hungryAt = Math.max(now, state.abilityPressedAt + GRACE_TICKS);
		}
		if (now >= state.hungryAt && !locked(player)) {
			player.setAttached(LOCKED, true);
		}
	}

	/**
	 * Hungry down to the level the player set (3 bars unless they changed it: owner, 2026-12-10, "have food auto eat once at 3 bars"): one item of
	 * food, at once. A hero's hands are full, so there's no chewing (ours), and the gun goes on. Once: when one wasn't enough to get over the level, no
	 * second one until hunger falls again or they've been out of hero mode. Minecraft's own code eats it: saturation, bowls, sounds, statistics.
	 */
	private static void autoEat(ServerPlayer player, HeroState state) {
		int bars = HeroManager.options(player).autoEat(), level = player.getFoodData().getFoodLevel();
		if (bars <= 0 || level > bars * 2 || !HeroManager.heroMode(player)) {
			state.autoAteAt = HeroState.NOT_EATEN;
			return;
		}
		if (level >= state.autoAteAt || !player.isAlive() || player.getAbilities().invulnerable || player.isSpectator()) {
			return;
		}
		net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
		// the hotbar first, then the rest (0 to 8, 9 to 35), the off hand last
		for (int slot = 0; slot <= net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND; slot++) {
			if (slot >= net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE && slot != net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND) {
				continue;
			}
			net.minecraft.world.item.ItemStack food = inventory.getItem(slot);
			if (plainFood(food)) {
				net.minecraft.network.chat.Component name = food.getHoverName();
				inventory.setItem(slot, food.finishUsingItem(player.level(), player));
				state.autoAteAt = player.getFoodData().getFoodLevel();
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("overcraft.hud.auto_ate", name));
				return;
			}
		}
	}

	/**
	 * Food that only feeds: nothing that gives an effect, good or bad (rotten flesh, raw chicken, pufferfish, spider eyes, golden apples, suspicious
	 * stew) or teleports (chorus fruit). Honey is food too: it only takes poison away.
	 */
	public static boolean plainFood(net.minecraft.world.item.ItemStack stack) {
		var consumable = stack.get(net.minecraft.core.component.DataComponents.CONSUMABLE);
		return !stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.FOOD) && consumable != null
			&& !stack.has(net.minecraft.core.component.DataComponents.SUSPICIOUS_STEW_EFFECTS)
			&& consumable.onConsumeEffects().stream().allMatch(e -> e instanceof net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect);
	}

	/** An exhaustion cost as this player pays it. */
	public static float scaled(ServerPlayer player, float amount) {
		return HeroManager.controls(player) ? amount * player.level().getGameRules().get(HERO_HUNGER) / 100f : amount;
	}

	/** A hero moved by their own legs or flight: water, ladders, rides, elytra and crouching keep Minecraft's own cost. */
	public static void moved(ServerPlayer player, double dx, double dz) {
		if (!HeroManager.controls(player) || player.isPassenger() || player.isSprinting() || player.isCrouching() || player.isInWater()
			|| player.onClimbable() || player.isFallFlying()) {
			return;
		}
		player.causeFoodExhaustion((float) Math.sqrt(dx * dx + dz * dz) * SPRINT_EXHAUSTION);
	}
}
