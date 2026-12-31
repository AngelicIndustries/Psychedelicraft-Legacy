package ivorius.psychedelicraft.mixins.angelica;

import ivorius.psychedelicraft.client.rendering.shaders.AngelicaShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.render.openGl.glObject.shader.GlShader", remap = false)
public abstract class MixinDistantSource
{
    @Inject(method = "loadFile(Ljava/lang/String;Z)Ljava/lang/String;", at = @At("RETURN"), require = 0, cancellable = true)
    private static void psychedelicraft$terrain(String path, boolean flag, CallbackInfoReturnable<String> cir)
    {
        String source = cir.getReturnValue();
        String patched = AngelicaShaders.distant(path, source);
        if (source != patched)
            cir.setReturnValue(patched);
    }
}
