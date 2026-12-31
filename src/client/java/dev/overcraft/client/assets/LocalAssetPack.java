package dev.overcraft.client.assets;

import dev.overcraft.Overcraft;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.world.flag.FeatureFlagSet;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The player's local Overwatch assets (hero models, textures, sounds), mounted as an always-on resource pack on top
 * of the mod's placeholders. They never come with the mod: the player makes the pack on their own machine
 * (tools/build_asset_pack.py) and it's read from outside the jar.
 *
 * Where: {@code -Dovercraft.assetPack=<zip or folder>}, else {@code <game dir>/mods/<modsZipName()>} (owner, 2026-11-18:
 * beside the jar is the easiest install; Fabric loads only .jar files from mods/, so the zip is left alone there), else the
 * same under the mod's other name ({@link #MODS_ZIPS}), else
 * {@code <game dir>/overcraft/overcraft-assets.zip}, else the folder {@code <game dir>/overcraft/overcraft-assets/}.
 * Missing: placeholders only.
 */
public final class LocalAssetPack implements RepositorySource {
	public static final String ID = "overcraft:local_assets";

	@Override
	public void loadPacks(Consumer<Pack> result) {
		Path path = find();
		if (path == null) {
			Overcraft.LOG.info("No local Overwatch asset pack (looked for mods/{} and overcraft/overcraft-assets.zip): placeholders only", modsZipName());
			return;
		}
		Pack.ResourcesSupplier resources = Files.isDirectory(path)
			? new PathPackResources.PathResourcesSupplier(path)
			: new FilePackResources.FileResourcesSupplier(path);
		// labelled with the mod's own display name (fabric.mod.json), not a fixed one: a build can go by another name
		String name = FabricLoader.getInstance().getModContainer("overcraft").map(m -> m.getMetadata().getName()).orElse("Overcraft");
		PackLocationInfo location = new PackLocationInfo(ID, Component.literal(name + ": local assets"), PackSource.BUILT_IN, Optional.empty());
		Pack.Metadata metadata = new Pack.Metadata(Component.literal(path.getFileName().toString()), PackCompatibility.COMPATIBLE,
			FeatureFlagSet.of(), List.of());
		result.accept(new Pack(location, resources, metadata, new PackSelectionConfig(true, Pack.Position.TOP, false)));
		Overcraft.LOG.info("Local Overwatch asset pack: {}", path);
	}

	/**
	 * The zip's name in mods/: the mod's display name (fabric.mod.json) in lower case, spaces as dashes, then "-assets.zip":
	 * overcraft-assets.zip. Builds up to 0.3.145 were handed out as "Mystery Mod" with mystery-mod-assets.zip (one name to tell
	 * the players).
	 */
	public static String modsZipName() {
		String name = FabricLoader.getInstance().getModContainer("overcraft").map(m -> m.getMetadata().getName()).orElse("Overcraft");
		return name.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "-") + "-assets.zip";
	}

	/**
	 * Every name a pack has been handed out under. 0.3.143 and 0.3.144 were built as "Overcraft", so they looked for
	 * overcraft-assets.zip and passed over the players' mystery-mod-assets.zip: placeholders for everything (owner,
	 * 2026-12-10: "v144 broke a lot of assets").
	 */
	private static final List<String> MODS_ZIPS = List.of("mystery-mod-assets.zip", "overcraft-assets.zip");

	public static @Nullable Path find() {
		String override = System.getProperty("overcraft.assetPack");
		if (override != null && !override.isBlank()) {
			Path path = Path.of(override);
			if (Files.exists(path)) {
				return path;
			}
			// a missing override falls through to the usual places
		}
		// mods/ first: it's where the bundle's install notes put the pack, and an older pack left in overcraft/ by an earlier
		// install's notes won over it, so a new build ran on old assets: no portraits, models or sounds (owner, 2026-11-25)
		Path dir = FabricLoader.getInstance().getGameDir().resolve("overcraft");
		Path mods = FabricLoader.getInstance().getGameDir().resolve("mods");
		// this build's own name first, then the others it may have come under
		java.util.LinkedHashSet<Path> candidates = new java.util.LinkedHashSet<>();
		candidates.add(mods.resolve(modsZipName()));
		MODS_ZIPS.forEach(name -> candidates.add(mods.resolve(name)));
		candidates.add(dir.resolve("overcraft-assets.zip"));
		candidates.add(dir.resolve("overcraft-assets"));
		List<Path> there = candidates.stream().filter(Files::exists).toList();
		if (!there.isEmpty()) {
			there.stream().skip(1).forEach(other ->
				Overcraft.LOG.warn("Another asset pack is at {}; it isn't used (delete it if it's old)", other));
			return there.getFirst();
		}
		return null;
	}
}
