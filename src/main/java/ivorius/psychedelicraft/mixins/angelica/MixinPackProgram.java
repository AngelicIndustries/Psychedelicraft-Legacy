package ivorius.psychedelicraft.mixins.angelica;

import ivorius.psychedelicraft.client.rendering.shaders.AngelicaWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.coderbot.iris.gl.program.ProgramUniforms", remap = false)
public abstract class MixinPackProgram
{
    @Shadow @Final private int program;

    @Inject(method = "update", at = @At("TAIL"), require = 0)
    private void psychedelicraft$update(CallbackInfo ci)
    {
        AngelicaWorld.upload(program);
    }
}
