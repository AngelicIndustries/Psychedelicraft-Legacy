package ivorius.psychedelicraft.mixins.angelica;

import ivorius.psychedelicraft.client.rendering.shaders.AngelicaShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.gtnewhorizons.angelica.glsm.ffp.VertexShaderGenerator", remap = false)
public abstract class MixinFixedSource
{
    @Inject(method = "generate", at = @At("RETURN"), require = 0, cancellable = true)
    private static void psychedelicraft$generate(CallbackInfoReturnable<String> cir)
    {
        cir.setReturnValue(AngelicaShaders.fixed(cir.getReturnValue()));
    }
}
