package dev.overcraft.client.model;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

import java.nio.file.Path;

/**
 * A hero model's texture, smoothly filtered and mipmapped like a real 3D game's (as Minecraft's TextureProviderMipped2d
 * does for resource textures). A plain one ({@link #registerSharp}) samples nearest-neighbour with no mipmaps: right for 16x16 pixel art,
 * but it turns a 2048 px Overwatch texture seen small into hard pixels and shimmer.
 */
public final class HeroTexture {
	/** Mip levels down to 16 px: below that a texture is one blur anyway. */
	private static final int MAX_MIP_LEVEL = 7;

	private HeroTexture() {
	}

	/** A model texture: anything with holes mipmaps as a cutout (Minecraft's AUTO), keeping hair and fringes whole. */
	public static void register(Identifier id, NativeImage image) {
		register(id, image, MipmapStrategy.AUTO);
	}

	/**
	 * With a mipmap strategy: MEAN for soft masks drawn blended (HUD shapes, effects). A cutout's smaller mips get 2.5%
	 * alpha added everywhere and their alpha rescaled (MipmapGenerator.scaleAlphaToCoverage), which drew a faint box
	 * round every HUD shape and distorted soft glows.
	 */
	public static void register(Identifier id, NativeImage image, MipmapStrategy strategy) {
		GpuDevice device = RenderSystem.getDevice();
		int levels = Math.min(MAX_MIP_LEVEL, Mth.log2(Math.min(image.getWidth(), image.getHeight())) - 4);
		Transparency transparency = image.computeTransparency();
		NativeImage[] mips = MipmapGenerator.generateMipLevels(id, new NativeImage[] {image}, Math.max(0, levels),
			strategy, 0.0F, transparency);
		GpuTexture texture = device.createTexture(id::toString, 5, GpuFormat.RGBA8_UNORM, image.getWidth(), image.getHeight(), 1, mips.length);
		for (int level = 0; level < mips.length; level++) {
			mips[level].writeToGpuTexture(device.createCommandEncoder(), texture, level, 0, 0, 0);
		}
		for (NativeImage mip : mips) {
			mip.close();
		}
		register(id, new TextureResources(texture, device.createTextureView(texture),
			RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.LINEAR, true)));
	}

	/** Sharp texels, as Minecraft's own art. The image is closed once it's uploaded. */
	public static void registerSharp(Identifier id, NativeImage image) {
		TextureResources texture = TextureResources.from2dImage(id::toString, image);
		image.close();
		register(id, texture);
	}

	private static void register(Identifier id, TextureResources texture) {
		TextureManager textures = Minecraft.getInstance().getTextureManager();
		textures.registerProvider(id, new Made(texture));
		// taken as its current texture now: one replaced before it was ever drawn would never be freed
		textures.getTexture(id);
	}

	/**
	 * A texture made here, not read from a resource: a resource reload keeps it, as it kept 26.3's dynamic textures, and it's freed when it's released or
	 * replaced. Minecraft's ExternalTextureProvider never frees its texture. A reload releases and creates again while its state is open ({@link State}).
	 */
	private static final class Made implements TextureProvider<State, TextureResources> {
		private final TextureResources texture;
		private volatile int reloading;

		private Made(TextureResources texture) {
			this.texture = texture;
		}

		@Override
		public State prepareState(ResourceManager resources, Identifier id) {
			return missingState();
		}

		@Override
		public synchronized State missingState() {
			reloading++;
			return new State(this);
		}

		private synchronized void done() {
			reloading--;
		}

		@Override
		public TextureResources createTexture(State state, Identifier id) {
			return texture;
		}

		@Override
		public void dumpContents(Identifier id, Path directory, TextureResources made) {
			made.dumpContents(id, directory);
		}

		@Override
		public void releaseTexture(TextureResources made) {
			if (reloading == 0) {
				made.close();
			}
		}
	}

	private record State(Made of) implements TextureProvider.IntermediaryResources {
		@Override
		public void close() {
			of.done();
		}
	}
}
