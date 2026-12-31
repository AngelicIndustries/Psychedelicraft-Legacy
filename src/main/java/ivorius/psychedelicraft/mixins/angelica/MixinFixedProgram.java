package ivorius.psychedelicraft.mixins.angelica;

import ivorius.psychedelicraft.client.rendering.shaders.AngelicaWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.gtnewhorizons.angelica.glsm.ffp.ShaderManager", remap = false)
public abstract class MixinFixedProgram
{
    @Shadow private int lastBoundProgramId;

    @Inject(method = "uploadUniforms", at = @At("RETURN"), require = 0)
    private void psychedelicraft$uploadUniforms(CallbackInfo ci)
    {
        AngelicaWorld.upload(lastBoundProgramId);
    }
}
