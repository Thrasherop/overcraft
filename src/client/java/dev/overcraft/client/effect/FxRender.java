package dev.overcraft.client.effect;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.BlendOp;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.overcraft.Overcraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * How effects are drawn: glows added to the scene (Overwatch draws its effects additive: "render additive", the
 * effects survey), full bright, both sides, behind solid things but not hiding each other. Colour textures with
 * their own alpha (the climb's dust) are blended instead.
 */
public final class FxRender {
	private static final java.util.List<RenderPipeline> OWN = new java.util.ArrayList<>();
	private static final RenderPipeline.Snippet NOTHING = RenderPipeline.builder().buildSnippet();
	private static final RenderPipeline.Snippet SAMPLER0 = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.SAMPLER0).buildSnippet();

	/** Additive by the vertex alpha (so effects fade), no depth writes, no culling, unlit. */
	private static final RenderPipeline ADDITIVE = own(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withLocation(Overcraft.id("pipeline/effect_additive"))
		.withVertexShader("core/entity")
		.withFragmentShader("core/entity")
		.withShaderDefine("EMISSIVE")
		.withShaderDefine("NO_OVERLAY")
		.withShaderDefine("NO_CARDINAL_LIGHTING")
		.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
		.withCull(false)
		.withVertexBinding(0, DefaultVertexFormat.ENTITY)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
		.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
		.build());

	/**
	 * The same under Improved Transparency: Minecraft's own additive form (OIT_ADDITIVE, as its lightning and energy swirl
	 * have), adding light without covering what's behind. With the emissive entity set (alpha-blended) every effect's quad
	 * covered the scene with its black texels: Orbital Ray a black square (found in the 0.3.29 second pass).
	 */
	private static RenderPipeline additiveOit(@Nullable OitStage stage) {
		return stage == null ? ADDITIVE : RenderPipelines.dynamicPipeline(stage, "overcraft_effect_additive", s -> RenderPipelines.finishDynamicPipeline(
			RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
				.withVertexShader("core/entity")
				.withFragmentShader("core/entity")
				.withShaderDefine("NO_CARDINAL_LIGHTING")
				.withShaderDefine("ALPHA_CUTOUT", 0.1F)
				.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
				.withCull(false)
				.withVertexBinding(0, DefaultVertexFormat.ENTITY)
				.withPrimitiveTopology(PrimitiveTopology.QUADS),
			"overcraft_effect_additive", true, s, null, oit -> oit.withShaderDefine("OIT_ADDITIVE"), null,
			colour -> colour.withShaderDefine("EMISSIVE").withShaderDefine("NO_OVERLAY"), null));
	}

	private static final Map<Identifier, RenderType> ADDITIVE_TYPES = new HashMap<>();

	/**
	 * Minecraft's cutout entity pipeline drawing triangles instead of quads: skinned hero models are triangles, and as
	 * quads each went up with a corner doubled (a third more vertices: the upload is what their drawing costs).
	 */
	private static final RenderPipeline HERO_CUTOUT = own(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withLocation(Overcraft.id("pipeline/hero_cutout"))
		.withVertexShader("core/entity")
		.withFragmentShader("core/entity")
		.withVertexBinding(0, DefaultVertexFormat.ENTITY)
		.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
		.withBindGroupLayout(BindGroupLayouts.LIGHTING)
		.withShaderDefine("ALPHA_CUTOUT", 0.1F)
		.withShaderDefine("PER_FACE_LIGHTING")
		.withBindGroupLayout(BindGroupLayouts.SAMPLER1)
		.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
		.withCull(false)
		.withColorTargetState(ColorTargetState.DEFAULT)
		.withDepthStencilState(DepthStencilState.DEFAULT)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.build());

	private static final Map<Identifier, RenderType> HERO_TYPES = new HashMap<>();

	/**
	 * A hero's body shadow (HeroModelRenderer.submitShadow), in two passes over the same flattened triangles, so that
	 * where they overlap (all of them lie on one plane, many layers deep) the ground darkens once: a depth test alone let
	 * every few overlapping ones through and the shadow came out speckled. The first marks the shadow's pixels in the
	 * frame's alpha: the least of 1 - strength there, however many triangles cover it, colour untouched. The second
	 * darkens each pixel by its mark and sets its alpha back to 1, so the next triangle over it changes nothing.
	 * Minecraft's entity shadow shader, in triangles, behind solid things, writing no depth.
	 */
	private static final RenderPipeline HERO_SHADOW_MARK = own(shadow()
		.withLocation(Overcraft.id("pipeline/hero_shadow_mark"))
		.withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(BlendFactor.ZERO, BlendFactor.ONE, BlendOp.ADD,
			BlendFactor.ONE, BlendFactor.ONE, BlendOp.MIN)), ColorTargetState.WRITE_ALPHA))
		.build());
	private static final RenderPipeline HERO_SHADOW_DARKEN = own(shadow()
		.withLocation(Overcraft.id("pipeline/hero_shadow_darken"))
		.withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(BlendFactor.ZERO, BlendFactor.DST_ALPHA, BlendOp.ADD,
			BlendFactor.ONE, BlendFactor.ZERO, BlendOp.ADD)), ColorTargetState.WRITE_ALL))
		.build());

	/**
	 * Improved Transparency's shadow: one blended pass (Minecraft's entity shadow, in triangles) with its order-independent
	 * pipelines; every blended render type needs them in that mode, or the frame crashes (found in the 0.3.29 release play).
	 */
	private static final RenderPipeline HERO_SHADOW_PLAIN = own(shadow()
		.withLocation(Overcraft.id("pipeline/hero_shadow_plain"))
		// blended, as Minecraft's ENTITY_SHADOW: the snippet has no colour target, and a type with none counts as unblended,
		// goes to the solid phase and crashes it ("color attachment count must match": found in the 0.3.29 second pass)
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.build());
	private static RenderPipeline heroShadowOitPipeline(@Nullable OitStage stage) {
		return stage == null ? HERO_SHADOW_PLAIN : RenderPipelines.dynamicPipeline(stage, "overcraft_hero_shadow",
			s -> RenderPipelines.finishDynamicPipeline(shadow(), "overcraft_hero_shadow", true, s, null));
	}

	/** Minecraft's entity shadow (RenderPipelines.entityShadow), in triangles and from both sides. */
	private static RenderPipeline.Builder shadow() {
		return RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
			.withVertexShader("core/rendertype_entity_shadow")
			.withFragmentShader("core/rendertype_entity_shadow")
			.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
			.withVertexBinding(0, DefaultVertexFormat.ENTITY)
			.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
			.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
			.withCull(false);
	}

	/**
	 * Our pipelines, compiled with Minecraft's as resources load (RenderPipelinesMixin), not at each one's first use in a fight: 26.4 closes its own list
	 * as soon as its class loads.
	 */
	private static RenderPipeline own(RenderPipeline pipeline) {
		OWN.add(pipeline);
		return pipeline;
	}

	/** Ours, for this render pass (RenderPipelinesMixin). */
	public static java.util.stream.Stream<PipelineCache.Key> toCompile(boolean improvedTransparency) {
		java.util.List<PipelineCache.Key> keys = new java.util.ArrayList<>();
		for (RenderPipeline pipeline : OWN) {
			keys.add(new PipelineCache.Key(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0)));
		}
		if (improvedTransparency) {
			RenderPipelines.precompiledOitPipelines(keys, FxRender::additiveOit, true);
			RenderPipelines.precompiledOitPipelines(keys, FxRender::heroShadowOitPipeline, true);
		}
		return keys.stream();
	}

	/** A GUI pipeline with a blend of its own: Minecraft's GUI one (RenderPipelines.gui), textured or a plain colour. */
	public static net.minecraft.client.gui.GuiPipeline gui(String name, boolean textured, BlendFunction blend) {
		RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(Overcraft.id("pipeline/" + name))
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withColorTargetState(new ColorTargetState(blend))
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.withVertexShader(textured ? "core/position_tex_color" : "core/gui")
			.withFragmentShader(textured ? "core/position_tex_color" : "core/gui")
			.withVertexBinding(0, textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR)
			.withSnippet(textured ? SAMPLER0 : NOTHING)
			.build();
		return net.minecraft.client.gui.GuiPipeline.of(() -> pipeline);
	}

	private static RenderType heroShadowMark;
	private static RenderType heroShadowDarken;
	private static RenderType heroShadowOit;

	/** A hero's body shadow in one blended pass, for Improved Transparency (vertex colour black at its strength). */
	public static RenderType heroShadowOit() {
		if (heroShadowOit == null) {
			heroShadowOit = RenderType.create("overcraft_hero_shadow_oit", RenderSetup.builder(FxRender::heroShadowOitPipeline)
				.withTexture("Sampler0", dev.overcraft.client.hud.HudShapes.WHITE).useLightmap().useOverlay()
				.setLayeringTransform(net.minecraft.client.renderer.rendertype.LayeringTransform.VIEW_OFFSET_Z_LAYERING)
				.createRenderSetup());
		}
		return heroShadowOit;
	}

	/** As RenderTypes.entityCutout, in triangles: hero models (their emit writes three corners a triangle). */
	public static RenderType heroCutout(Identifier texture) {
		return HERO_TYPES.computeIfAbsent(texture, t -> RenderType.create("overcraft_hero_cutout",
			RenderSetup.nonOitBuilder(HERO_CUTOUT).withTexture("Sampler0", t).useLightmap().useOverlay().affectsCrumbling()
				.setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup()));
	}

	/** A hero's body shadow, first pass: its pixels marked (vertex alpha 1 - strength). */
	public static RenderType heroShadowMark() {
		if (heroShadowMark == null) {
			heroShadowMark = shadowType("overcraft_hero_shadow_mark", HERO_SHADOW_MARK);
		}
		return heroShadowMark;
	}

	/** A hero's body shadow, second pass: the marked pixels darkened once (vertex colour white). */
	public static RenderType heroShadowDarken() {
		if (heroShadowDarken == null) {
			heroShadowDarken = shadowType("overcraft_hero_shadow_darken", HERO_SHADOW_DARKEN);
		}
		return heroShadowDarken;
	}

	/** Set up as Minecraft's entity shadow is (nudged toward the camera off the ground it lies on). */
	private static RenderType shadowType(String name, RenderPipeline pipeline) {
		return RenderType.create(name, RenderSetup.nonOitBuilder(pipeline)
			.withTexture("Sampler0", dev.overcraft.client.hud.HudShapes.WHITE).useLightmap().useOverlay()
			.setLayeringTransform(net.minecraft.client.renderer.rendertype.LayeringTransform.VIEW_OFFSET_Z_LAYERING)
			.createRenderSetup());
	}

	private FxRender() {
	}

	public static RenderType additive(Identifier texture) {
		return ADDITIVE_TYPES.computeIfAbsent(texture, t -> RenderType.create("overcraft_effect_additive",
			RenderSetup.builder(FxRender::additiveOit)
				.withTexture("Sampler0", t).useLightmap().useOverlay().sortOnUpload().createRenderSetup()));
	}

	/**
	 * Added light on a model's own surface (HeroModelRenderer's glows): as {@link #additive}, not sorted on upload. Added light sums the same in any order, and the sort
	 * would run over these meshes every frame.
	 */
	public static RenderType glow(Identifier texture) {
		return GLOW_TYPES.computeIfAbsent(texture, t -> RenderType.create("overcraft_model_glow",
			RenderSetup.builder(FxRender::additiveOit)
				.withTexture("Sampler0", t).useLightmap().useOverlay().createRenderSetup()));
	}

	private static final java.util.Map<Identifier, RenderType> GLOW_TYPES = new java.util.HashMap<>();

	/** Blended by the texture's own alpha (colour sprites), full bright, no depth writes. */
	public static RenderType blended(Identifier texture) {
		return RenderTypes.eyes(texture);
	}
}
