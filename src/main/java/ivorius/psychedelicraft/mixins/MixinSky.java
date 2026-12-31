package ivorius.psychedelicraft.mixins;

import ivorius.psychedelicraft.client.rendering.shaders.PSRenderStates;
import net.minecraft.client.renderer.RenderGlobal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderGlobal.class)
public abstract class MixinSky
{
    @Inject(method = "renderClouds", at = @At("HEAD"))
    private void psychedelicraft$beginClouds(float partialTicks, CallbackInfo ci)
    {
        PSRenderStates.setClouds(true);
    }

    @Inject(method = "renderClouds", at = @At("RETURN"))
    private void psychedelicraft$endClouds(float partialTicks, CallbackInfo ci)
    {
        PSRenderStates.setClouds(false);
    }

    @Inject(method = "renderSky", at = @At("HEAD"))
    private void psychedelicraft$beginSky(float partialTicks, CallbackInfo ci)
    {
        PSRenderStates.setSky(true);
    }

    @Inject(method = "renderSky", at = @At("RETURN"))
    private void psychedelicraft$endSky(float partialTicks, CallbackInfo ci)
    {
        PSRenderStates.setSky(false);
    }
}
