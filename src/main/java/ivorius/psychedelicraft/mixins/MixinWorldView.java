package ivorius.psychedelicraft.mixins;

import ivorius.psychedelicraft.client.rendering.shaders.PSRenderStates;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class MixinWorldView
{
    @Inject(method = "setupCameraTransform", at = @At("RETURN"))
    private void psychedelicraft$captureView(float partialTicks, int eye, CallbackInfo ci)
    {
        PSRenderStates.captureView(partialTicks);
    }
}
