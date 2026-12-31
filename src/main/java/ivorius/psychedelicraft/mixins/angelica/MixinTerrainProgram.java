package ivorius.psychedelicraft.mixins.angelica;

import ivorius.psychedelicraft.client.rendering.shaders.AngelicaWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.embeddedt.embeddium.impl.gl.shader.GlProgram", remap = false)
public abstract class MixinTerrainProgram
{

    @Inject(method = "bind", at = @At("RETURN"), require = 0)
    private void psychedelicraft$bind(CallbackInfo ci)
    {
        AngelicaWorld.uploadCurrent();
    }
}
