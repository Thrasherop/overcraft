package dev.overcraft.client.mixin;

import com.mojang.blaze3d.pipeline.PipelineCache;
import dev.overcraft.client.effect.FxRender;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/** Our pipelines compile with Minecraft's as resources load (FxRender.own). */
@Mixin(RenderPipelines.class)
public abstract class RenderPipelinesMixin {
	@Inject(method = "dynamicPipelinesToPrecompile", at = @At("RETURN"), cancellable = true)
	private static void overcraft$ours(ShaderManager.PipelineCompilationContext context, CallbackInfoReturnable<Stream<PipelineCache.Key>> cir) {
		cir.setReturnValue(Stream.concat(cir.getReturnValue(), FxRender.toCompile(context.options().improvedTransparency)));
	}
}
