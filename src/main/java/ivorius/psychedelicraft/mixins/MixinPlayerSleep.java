package ivorius.psychedelicraft.mixins;

import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.events.SleepProgress;
import net.minecraft.entity.player.EntityPlayer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityPlayer.class)
public abstract class MixinPlayerSleep
{
    @Shadow private int sleepTimer;
    @Unique private double psychedelicraft$remainder;

    // Only the first increment is in bed. Leave the wake-up animation and vanilla's cap alone.
    @Inject(method = "onUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayer;sleepTimer:I",
            opcode = Opcodes.PUTFIELD, ordinal = 0, shift = At.Shift.AFTER), require = 1)
    private void psychedelicraft$advanceSleep(CallbackInfo ci)
    {
        if (sleepTimer > 100)
            return;
        DrugProperties drugs = DrugProperties.getDrugProperties((EntityPlayer) (Object) this);
        if (drugs == null || !drugs.hasActiveDrugs())
        {
            psychedelicraft$remainder = 0;
            return;
        }
        double progress = psychedelicraft$remainder + SleepProgress.perTick(drugs.getDrugValue("Caffeine"),
                drugs.getDrugValue("Cocaine"), drugs.getDrugValue("Alcohol"));
        int wholeTicks = (int) progress;
        sleepTimer += wholeTicks - 1;
        psychedelicraft$remainder = progress - wholeTicks;
    }

    @Inject(method = "wakeUpPlayer", at = @At("HEAD"))
    private void psychedelicraft$resetSleep(boolean immediately, boolean updateWorld, boolean spawnPoint, CallbackInfo ci)
    {
        psychedelicraft$remainder = 0;
    }
}
