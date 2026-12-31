package ivorius.psychedelicraft.mixins;

import ivorius.psychedelicraft.client.rendering.DrugEffectInterpreter;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBiped.class)
public abstract class MixinPlayerPose
{
    @Shadow public ModelRenderer bipedHead;
    @Shadow public ModelRenderer bipedHeadwear;
    @Shadow public ModelRenderer bipedLeftArm;
    @Shadow public ModelRenderer bipedRightArm;

    @Unique private boolean psychedelicraft$tilted;
    @Unique private float psychedelicraft$previousHeadRoll;
    @Unique private float psychedelicraft$previousHatRoll;

    // Vanilla resets pitch and yaw each frame but reuses roll across entities.
    @Inject(method = "setRotationAngles", at = @At("HEAD"))
    private void psychedelicraft$restoreRoll(CallbackInfo ci)
    {
        if (psychedelicraft$tilted)
        {
            bipedHead.rotateAngleZ = psychedelicraft$previousHeadRoll;
            bipedHeadwear.rotateAngleZ = psychedelicraft$previousHatRoll;
            psychedelicraft$tilted = false;
        }
    }

    @Inject(method = "setRotationAngles", at = @At("TAIL"))
    private void psychedelicraft$pose(float swing, float amount, float age, float yaw, float pitch,
                                     float scale, Entity entity, CallbackInfo ci)
    {
        // RenderPlayer.renderFirstPersonArm passes zero age. Its separate hand hook already shakes it.
        if (!(entity instanceof EntityPlayer) || age == 0)
            return;
        DrugProperties drugs = DrugProperties.getDrugProperties(entity);
        if (drugs == null || !drugs.hasActiveDrugs())
            return;

        float tick = entity.ticksExisted + (age - (int) age);
        float x = DrugEffectInterpreter.getHandShiftX(drugs, tick) * 2;
        float y = DrugEffectInterpreter.getHandShiftY(drugs, tick);
        bipedLeftArm.rotateAngleX += x;
        bipedRightArm.rotateAngleX -= x;
        bipedLeftArm.rotateAngleZ += y;
        bipedRightArm.rotateAngleZ -= y;
        bipedHead.rotateAngleX += DrugEffectInterpreter.getCameraShiftX(drugs, tick);
        bipedHead.rotateAngleY += DrugEffectInterpreter.getCameraShiftY(drugs, tick);
        psychedelicraft$previousHeadRoll = bipedHead.rotateAngleZ;
        psychedelicraft$previousHatRoll = bipedHeadwear.rotateAngleZ;
        psychedelicraft$tilted = true;
        bipedHead.rotateAngleZ += Math.min(1, drugs.getDrugValue("Alcohol") + drugs.getDrugValue("Kava"));
        bipedHeadwear.rotateAngleX = bipedHead.rotateAngleX;
        bipedHeadwear.rotateAngleY = bipedHead.rotateAngleY;
        bipedHeadwear.rotateAngleZ = bipedHead.rotateAngleZ;
    }
}
