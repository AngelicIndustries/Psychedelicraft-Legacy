package ivorius.psychedelicraft.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import ivorius.psychedelicraft.client.rendering.DrugRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderGlobal.class)
public abstract class MixinCameraBody
{
    // Only affect vanilla's decision to draw the camera entity. Leave the F5 setting,
    // camera distance, mouse picking and player position untouched.
    @ModifyExpressionValue(method = "renderEntities", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/settings/GameSettings;thirdPersonView:I"), require = 0)
    private int psychedelicraft$showBody(int perspective)
    {
        return perspective == 0 && DrugRenderer.isDetached() ? 1 : perspective;
    }
}
