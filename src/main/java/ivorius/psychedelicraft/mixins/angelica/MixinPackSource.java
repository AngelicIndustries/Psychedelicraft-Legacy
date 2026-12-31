package ivorius.psychedelicraft.mixins.angelica;

import ivorius.psychedelicraft.client.rendering.shaders.AngelicaShaders;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Pseudo
@Mixin(targets = "net.coderbot.iris.shaderpack.ProgramSource", remap = false)
public abstract class MixinPackSource
{
    @Shadow @Final private String name;
    @Shadow @Final private String vertexSource;
    @Shadow @Final private String fragmentSource;
    @Shadow public abstract Optional<String> getGeometrySource();
    @Shadow public abstract Optional<String> getTessEvalSource();

    private boolean psychedelicraft$world()
    {
        return AngelicaShaders.worldProgram(name) && !getGeometrySource().isPresent() && !getTessEvalSource().isPresent();
    }

    @Inject(method = "getVertexSource", at = @At("RETURN"), require = 0, cancellable = true)
    private void psychedelicraft$vertex(CallbackInfoReturnable<Optional<String>> cir)
    {
        if (psychedelicraft$world() && cir.getReturnValue().isPresent())
            cir.setReturnValue(Optional.of(AngelicaShaders.packVertex(cir.getReturnValue().get(), fragmentSource)));
    }

    @Inject(method = "getFragmentSource", at = @At("RETURN"), require = 0, cancellable = true)
    private void psychedelicraft$fragment(CallbackInfoReturnable<Optional<String>> cir)
    {
        if (psychedelicraft$world() && cir.getReturnValue().isPresent())
            cir.setReturnValue(Optional.of(AngelicaShaders.packFragment(name, vertexSource, cir.getReturnValue().get())));
    }
}
