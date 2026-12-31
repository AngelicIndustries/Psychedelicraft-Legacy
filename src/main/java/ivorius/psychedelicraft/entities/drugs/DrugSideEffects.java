package ivorius.psychedelicraft.entities.drugs;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.Random;

public class DrugSideEffects
{
    public static final DamageSource HEART_ATTACK = source("heartAttack");
    public static final DamageSource KIDNEY_FAILURE = source("kidneyFailure");
    public static final DamageSource IN_SLEEP = source("inSleep");

    private static DamageSource source(String name)
    {
        return new DamageSource("psychedelicraft." + name).setDamageBypassesArmor().setDamageIsAbsolute();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onHurt(LivingHurtEvent event)
    {
        if (event.source == DamageSource.outOfWorld || event.ammount >= Integer.MAX_VALUE)
            return;

        DrugProperties properties = DrugProperties.getDrugProperties(event.entityLiving);
        if (properties != null && properties.hasActiveDrugs())
            for (Drug drug : properties.getAllDrugs())
                event.ammount *= drug.painMultiplier();

        // An earlier handler (e.g. cancer progression) can amplify the original capped hit.
        DamageSource source = event.source;
        if (event.entityLiving.worldObj != null && event.entityLiving.worldObj.difficultySetting == EnumDifficulty.PEACEFUL
                && (source == HEART_ATTACK || source == IN_SLEEP || source == KIDNEY_FAILURE
                || source == Psychedelicraft.alcoholPoisoning || source == Psychedelicraft.heartFailure
                || source == Psychedelicraft.respiratoryFailure || source == Psychedelicraft.stroke))
            event.ammount = Math.max(0, Math.min(event.entityLiving.getHealth() - 0.5f, event.ammount));
    }

    public static boolean damage(EntityLivingBase entity, DamageSource source, float amount)
    {
        if (entity.worldObj.isRemote)
            return false;

        float health = entity.getHealth();
        switch (entity.worldObj.difficultySetting)
        {
            case PEACEFUL: amount = Math.min(health - 0.5f, amount); break;
            case EASY: amount *= 0.5f; break;
            case HARD: amount *= 0.75f; break;
            default: break;
        }
        if (entity.worldObj.getWorldInfo().isHardcoreModeEnabled() && amount >= health)
        {
            Random random = entity.getRNG();
            amount = random.nextInt(200) == 0 ? health - 0.5f
                    : health * (0.8f + 0.3f * (random.nextFloat() - random.nextFloat()));
        }
        return amount > 0 && entity.attackEntityFrom(source, amount);
    }
}
