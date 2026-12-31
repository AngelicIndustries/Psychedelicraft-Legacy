package ivorius.psychedelicraft.mixins.angelica;

import ivorius.psychedelicraft.client.rendering.shaders.AngelicaShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.embeddedt.embeddium.impl.render.shader.ShaderLoader", remap = false)
public abstract class MixinTerrainSource
{
    @Inject(method = "getShaderSource", at = @At("RETURN"), require = 0, cancellable = true)
    private static void psychedelicraft$getShaderSource(String path, CallbackInfoReturnable<String> cir)
    {
        String original = cir.getReturnValue();
        String patched = AngelicaShaders.terrain(path, original);
        if (patched != original)
            cir.setReturnValue(patched);
    }
}
