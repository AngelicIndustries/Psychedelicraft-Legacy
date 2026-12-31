/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.entities.drugs;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

public interface Drug
{
    void update(EntityLivingBase entity, DrugProperties drugProperties);

    void reset(EntityLivingBase entity, DrugProperties drugProperties);

    /** Called when the entity wakes up from sleeping. Sleep clears the drug by default. */
    default void onWakeUp(EntityLivingBase entity, DrugProperties drugProperties)
    {
        reset(entity, drugProperties);
    }

    void writeToNBT(NBTTagCompound compound);

    void readFromNBT(NBTTagCompound compound);

    double getActiveValue();

    void addToDesiredValue(double effect);

    void setDesiredValue(double effect);

    boolean isVisible();

    void setLocked(boolean drugLocked);

    boolean isLocked();

    /** Server side, after every drug has updated for the current tick. Return true to reset this drug. */
    default boolean tickSideEffects(EntityLivingBase entity, DrugProperties properties, float pulse, float volume)
    {
        return false;
    }

    default float painMultiplier() { return 1; }

    default float hungerSuppression() { return 0; }

    default float drowsiness() { return 0; }

    default float inversionHallucinationStrength() { return 0; }

    default float weightlessness() { return 0; }

    default float shatteringWaves() { return 0; }

    default float bubblingWaves() { return 0; }

    default float rainbowWaves() { return 0; }

    float heartbeatVolume();

    float heartbeatSpeed();

    float breathVolume();

    float breathSpeed();

    float randomJumpChance();

    float randomPunchChance();

    float digSpeedModifier();

    float speedModifier();

    float soundVolumeModifier();

    EntityPlayer.EnumStatus getSleepStatus();

    void applyContrastColorization(float[] rgba);

    void applyColorBloom(float[] rgba);

    float desaturationHallucinationStrength();

    float superSaturationHallucinationStrength();

    float contextualHallucinationStrength();

    float colorHallucinationStrength();

    float movementHallucinationStrength();

    float handTrembleStrength();

    float viewTrembleStrength();

    float headMotionInertness();

    float bloomHallucinationStrength();

    float viewWobblyness();

    float doubleVision();

    @SideOnly(Side.CLIENT)
    void drawOverlays(float partialTicks, EntityLivingBase entity, int updateCounter, int width, int height, DrugProperties drugProperties);

    float motionBlur();
}
