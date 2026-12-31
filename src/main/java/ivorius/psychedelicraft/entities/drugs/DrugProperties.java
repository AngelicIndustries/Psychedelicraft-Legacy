/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.entities.drugs;

import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import ivorius.ivtoolkit.network.PartialUpdateHandler;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.achievements.PSAchievementList;
import ivorius.psychedelicraft.entities.drugs.effects.DrugSimple;
import ivorius.psychedelicraft.client.rendering.IDrugRenderer;
import ivorius.psychedelicraft.entities.PSAccessHelperEntity;
import ivorius.psychedelicraft.network.PSNetworkHelperServer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import java.util.*;

public class DrugProperties implements IExtendedEntityProperties, PartialUpdateHandler
{
    public static final UUID drugUUID = UUID.fromString("2da054e7-0fe0-4fb4-bf2c-a185a5f72aa1"); // Randomly gen'd
    public static final String EEP_KEY = "DrugHelper";
    public static final String EEP_CMP_KEY = "drugData";

    public static boolean waterOverlayEnabled;
    public static boolean hurtOverlayEnabled;
    public static float[] digitalEffectPixelRescale;

    private Map<String, Drug> drugs;
    public List<DrugInfluence> influences;

    public boolean hasChanges;
    private static final int MAX_CARDIAC_ARREST_TIME = 2000;
    private static final int RECOVERY_COOLDOWN = 20;
    private int cardiacArrestTicks;
    private int cardiacRecovery;
    private int strokeIntensity;
    private int strokeRecovery;
    private boolean anyActiveDrugs;
    private boolean speedModifierDirty = true;

    public IDrugRenderer renderer;
    public DrugMessageDistorter messageDistorter;
    public DrugHallucinationManager hallucinationManager;
    public DrugMusicManager musicManager;

    public int ticksExisted = 0;

    public int timeBreathingSmoke;
    public float[] breathSmokeColor;

    public int delayUntilHeartbeat;
    public boolean heartbeatThisTick;
    public int delayUntilBreath;
    public boolean lastBreathWasIn;

    public DrugProperties(EntityLivingBase entity)
    {
        drugs = new HashMap<>();
        influences = new ArrayList<>();

        messageDistorter = new DrugMessageDistorter();
        hallucinationManager = new DrugHallucinationManager();
        musicManager = new DrugMusicManager();

        for (Pair<String, Drug> pair : DrugRegistry.createDrugs(entity))
            drugs.put(pair.getKey(), pair.getValue());
    }

    @Nullable
    public static DrugProperties getDrugProperties(Entity entity)
    {
        if (entity != null)
            return (DrugProperties) entity.getExtendedProperties(EEP_KEY);

        return null;
    }

    public static void initInEntity(Entity entity)
    {
        if (entity instanceof EntityLivingBase)
        {
            entity.registerExtendedProperties(EEP_KEY, new DrugProperties((EntityLivingBase) entity));
            DrugProperties drugProperties = getDrugProperties(entity);

            if (drugProperties != null)
                Psychedelicraft.proxy.createDrugRenderer(drugProperties);
        }
    }

    public boolean hasActiveDrugs()
    {
        return anyActiveDrugs;
    }

    public void addDrug(String drugName, Drug drug)
    {
        drugs.put(drugName, drug);
        if (drug != null && drug.getActiveValue() > 0.0)
        {
            anyActiveDrugs = true;
            speedModifierDirty = true;
        }
    }

    @Nullable
    public Drug getDrug(String drugName)
    {
        return drugs.get(drugName);
    }

    public float getDrugValue(String drugName)
    {
        return (float) drugs.get(drugName).getActiveValue();
    }

    public void addToDrug(String drugName, double effect)
    {
        if (!drugs.containsKey(drugName))
        {
            Psychedelicraft.logger.warn("Tried to add to drug " + drugName);
            return;
        }

        hasChanges = true;
        anyActiveDrugs = true;
        speedModifierDirty = true;
        drugs.get(drugName).addToDesiredValue(effect);
    }

    public void setDrugValue(String drugName, double effect)
    {
        if (!drugs.containsKey(drugName))
        {
            Psychedelicraft.logger.warn("Tried to set drug value " + drugName);
            return;
        }

        hasChanges = true;
        anyActiveDrugs = true;
        speedModifierDirty = true;
        drugs.get(drugName).setDesiredValue(effect);
    }

    public void addToDrug(DrugInfluence influence)
    {
        hasChanges = true;
        anyActiveDrugs = true;
        speedModifierDirty = true;
        influences.add(influence);
    }

    public Collection<Drug> getAllDrugs()
    {
        return drugs.values();
    }

    public Set<String> getAllDrugNames()
    {
        return drugs.keySet();
    }

    public String[] getAllVisibleDrugNames()
    {
        List<String> visibleDrugs = new ArrayList<>();

        for (String s : drugs.keySet())
        {
            if (drugs.get(s).isVisible())
                visibleDrugs.add(s);
        }

        String[] returnArray = new String[visibleDrugs.size()];
        visibleDrugs.toArray(returnArray);

        return returnArray;
    }

    public boolean doesDrugExist(String name)
    {
        return drugs.containsKey(name);
    }

    public void startBreathingSmoke(int time, float[] color)
    {
        if (color != null)
            this.breathSmokeColor = color;
        else
            this.breathSmokeColor = new float[]{1.0f, 1.0f, 1.0f};

        this.timeBreathingSmoke = time + 10; //10 is the time spent breathing in
    }

    public float getCardiacArrestProgress()
    {
        return Math.min(1, cardiacArrestTicks / (float) MAX_CARDIAC_ARREST_TIME);
    }

    public void increaseCardiacArrest()
    {
        cardiacArrestTicks++;
        cardiacRecovery = RECOVERY_COOLDOWN;
    }

    public boolean rollStroke(EntityLivingBase entity)
    {
        if (getCardiacArrestProgress() > 0.25f)
            return false;

        strokeIntensity++;
        strokeRecovery = RECOVERY_COOLDOWN;
        DrugSideEffects.damage(entity, Psychedelicraft.stroke, Math.min(1 + strokeIntensity, 10));
        return !entity.isEntityAlive();
    }

    private void tickSideEffects(EntityLivingBase entity, Random random)
    {
        if (strokeRecovery > 0 && --strokeRecovery == 0)
            strokeIntensity = 0;

        int previous = cardiacArrestTicks;
        float pulse = 1;
        float volume = 0;
        float drowsiness = 0;
        for (Drug drug : drugs.values())
        {
            pulse += drug.heartbeatSpeed();
            volume += drug.heartbeatVolume();
            drowsiness += drug.drowsiness();
        }

        if (pulse <= 0.5f)
        {
            int attempts = 10 + random.nextInt(50);
            for (int i = 0; i < attempts; i++)
                if (random.nextBoolean())
                    increaseCardiacArrest();
        }
        else if (pulse > 0.8f && pulse < 2.8f)
            cardiacArrestTicks /= 2;

        if (cardiacArrestTicks > 0 && (cardiacRecovery <= 0 || --cardiacRecovery <= 0))
            cardiacArrestTicks--;

        for (Drug drug : drugs.values())
        {
            if (drug.getActiveValue() <= 0)
                continue;
            boolean reset = drug.tickSideEffects(entity, this, pulse, volume);
            if (!reset && pulse > 3)
            {
                increaseCardiacArrest();
                reset = true;
            }
            if (reset && !drug.isLocked())
            {
                // A cleared drug can still be active during its fade-out.
                if (!(drug instanceof DrugSimple) || ((DrugSimple) drug).getDesiredValue() != 0)
                    hasChanges = true;
                drug.reset(entity, this);
            }
        }

        if (entity instanceof EntityPlayer && drowsiness > 0 && random.nextFloat() < drowsiness)
            ((EntityPlayer) entity).addExhaustion(0.05f);

        if (cardiacArrestTicks > MAX_CARDIAC_ARREST_TIME)
        {
            if (previous <= MAX_CARDIAC_ARREST_TIME && entity instanceof EntityPlayer)
                ((EntityPlayer) entity).triggerAchievement(PSAchievementList.heartAttack);
            if (random.nextInt(200) == 0 || entity.isPlayerSleeping())
            {
                cardiacArrestTicks = 0;
                DrugSideEffects.damage(entity, DrugSideEffects.HEART_ATTACK, Integer.MAX_VALUE);
            }
        }
        // Keep the client in step without broadcasting the entire drug list every tick.
        if (previous != cardiacArrestTicks && (ticksExisted % 20 == 0 || cardiacArrestTicks == 0 || previous == 0))
            hasChanges = true;
    }

    public void updateDrugEffects(EntityLivingBase entity)
    {
        Random random = entity.getRNG();

        if (ticksExisted % 5 == 0 && !influences.isEmpty()) //4 times / sec is enough
        {
            for (Iterator<DrugInfluence> iterator = influences.iterator(); iterator.hasNext(); )
            {
                DrugInfluence influence = iterator.next();
                influence.update(this);

                if (influence.isDone())
                    iterator.remove();
            }
        }

        boolean active = false;
        for (Drug drug : drugs.values())
        {
            drug.update(entity, this);
            if (drug.getActiveValue() > 0.0)
                active = true;
        }
        anyActiveDrugs = active;

        if (!entity.worldObj.isRemote && (active || cardiacArrestTicks > 0 || strokeRecovery > 0))
            tickSideEffects(entity, random);

        if (entity.worldObj.isRemote)
        {
            hallucinationManager.update(entity, this);
            musicManager.update(entity, this);

            heartbeatThisTick = false;
            if (delayUntilHeartbeat > 0)
                delayUntilHeartbeat--;
            if (delayUntilBreath > 0)
                delayUntilBreath--;

            if (active)
            {
                if (delayUntilHeartbeat == 0)
                {
                    float heartbeatVolume = 0.0f;
                    for (Drug drug : getAllDrugs())
                        heartbeatVolume += drug.heartbeatVolume();

                    if (heartbeatVolume > 0.0f)
                    {
                        float speed = 1.0f;
                        for (Drug drug : getAllDrugs())
                            speed += drug.heartbeatSpeed();

                        // A pulse at or below 1 used to give a negative or endless delay, and the heart never beat again.
                        // Slow pulses now wait up to 350 ticks, as upstream does, and no delay is longer than that.
                        delayUntilHeartbeat = speed <= 1.0f
                                ? MathHelper.ceiling_float_int(350.0f * (speed == 1.0f ? 1.0f : 1.0f - Math.max(0, speed)))
                                : Math.min(350, MathHelper.floor_float(35.0f / (speed - 1.0f)));
                        heartbeatThisTick = true;
                        entity.worldObj.playSound(entity.posX, entity.posY, entity.posZ, Psychedelicraft.modBase + "heartBeat", heartbeatVolume, Math.max(0.01f, speed), false);
                    }
                }

                if (delayUntilBreath == 0)
                {
                    float breathVolume = 0.0f;
                    for (Drug drug : getAllDrugs())
                        breathVolume += drug.breathVolume();

                    lastBreathWasIn = !lastBreathWasIn;

                    if (breathVolume > 0.0f)
                    {
                        float speed = 1.0f;
                        for (Drug drug : getAllDrugs())
                            speed += drug.breathSpeed();
                        delayUntilBreath = MathHelper.floor_float(30.0f / speed);

                        entity.worldObj.playSound(entity.posX, entity.posY, entity.posZ, Psychedelicraft.modBase + "breath", breathVolume, speed * 0.1f + 0.9f + (lastBreathWasIn ? 0.15f : 0.0f), false);
                    }
                }

                if (entity.onGround)
                {
                    float jumpChance = 0.0f;
                    for (Drug drug : getAllDrugs())
                        jumpChance += drug.randomJumpChance();

                    if (random.nextFloat() < jumpChance)
                        PSAccessHelperEntity.jump(entity);
                }

                if (!entity.isSwingInProgress)
                {
                    float punchChance = 0.0f;
                    for (Drug drug : getAllDrugs())
                        punchChance += drug.randomPunchChance();

                    if (random.nextFloat() < punchChance)
                        entity.swingItem();
                }
            }
        }

        if (timeBreathingSmoke > 0)
        {
            timeBreathingSmoke--;

            if (timeBreathingSmoke > 10 && entity.worldObj.isRemote)
            {
                Vec3 look = entity.getLookVec();

                if (random.nextInt(2) == 0)
                {
                    float s = random.nextFloat() * 0.05f + 0.1f;
                    Psychedelicraft.proxy.spawnColoredParticle(entity, breathSmokeColor, look, s, 1.0f);
                }
                if (random.nextInt(5) == 0)
                {
                    float s = random.nextFloat() * 0.05f + 0.1f;
                    Psychedelicraft.proxy.spawnColoredParticle(entity, breathSmokeColor, look, s, 2.5f);
                }
            }
        }

        if (renderer != null && entity.worldObj.isRemote)
            renderer.update(this, entity);

        if (active || cardiacArrestTicks > 0 || speedModifierDirty)
        {
            changeDrugModifierMultiply(entity, SharedMonsterAttributes.movementSpeed, getSpeedModifier(entity));
            speedModifierDirty = active || cardiacArrestTicks > 0;
        }

        ticksExisted++;

        if (hasChanges)
        {
            hasChanges = false;

            if (!entity.worldObj.isRemote)
                PSNetworkHelperServer.sendEEPUpdatePacket(entity, EEP_KEY, "DrugData", Psychedelicraft.network);
        }
    }

    public void readFromNBT(NBTTagCompound tagCompound, boolean fromPacket)
    {
        NBTTagCompound drugData = tagCompound.hasKey("Drugs", Constants.NBT.TAG_COMPOUND) ? tagCompound.getCompoundTag("Drugs")
                : tagCompound; // legacy
        for (String key : drugs.keySet())
            drugs.get(key).readFromNBT(drugData.getCompoundTag(key));

        influences.clear();
        NBTTagList influenceTagList = tagCompound.getTagList("drugInfluences", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < influenceTagList.tagCount(); i++)
        {
            NBTTagCompound compound = influenceTagList.getCompoundTagAt(i);

            Class<? extends DrugInfluence> influenceClass = DrugRegistry.getClass(compound.getString("influenceClass"));

            if (influenceClass != null)
            {
                DrugInfluence inf = null;

                try
                {
                    inf = influenceClass.newInstance();
                }
                catch (InstantiationException | IllegalAccessException e)
                {
                    e.printStackTrace();
                }

                if (inf != null)
                {
                    inf.readFromNBT(compound);
                    addToDrug(inf);
                }
            }
        }

        cardiacArrestTicks = tagCompound.getInteger("cardiacArrestTicks");
        cardiacRecovery = tagCompound.getInteger("cardiacRecovery");
        strokeIntensity = tagCompound.getInteger("strokeIntensity");
        strokeRecovery = tagCompound.getInteger("strokeRecovery");
        this.ticksExisted = tagCompound.getInteger("drugsTicksExisted");
        this.anyActiveDrugs = true;
        this.speedModifierDirty = true;

        if (fromPacket)
            hasChanges = true;
    }

    public void writeToNBT(NBTTagCompound compound)
    {
        NBTTagCompound drugsComp = new NBTTagCompound();
        for (String key : drugs.keySet())
        {
            NBTTagCompound cmp = new NBTTagCompound();
            drugs.get(key).writeToNBT(cmp);
            drugsComp.setTag(key, cmp);
        }
        compound.setTag("Drugs", drugsComp);

        NBTTagList influenceTagList = new NBTTagList();
        for (DrugInfluence influence : influences)
        {
            NBTTagCompound infCompound = new NBTTagCompound();
            influence.writeToNBT(infCompound);
            infCompound.setString("influenceClass", DrugRegistry.getID(influence.getClass()));
            influenceTagList.appendTag(infCompound);
        }
        compound.setTag("drugInfluences", influenceTagList);

        compound.setInteger("cardiacArrestTicks", cardiacArrestTicks);
        compound.setInteger("cardiacRecovery", cardiacRecovery);
        compound.setInteger("strokeIntensity", strokeIntensity);
        compound.setInteger("strokeRecovery", strokeRecovery);
        compound.setInteger("drugsTicksExisted", ticksExisted);
    }

    public NBTTagCompound createNBTTagCompound()
    {
        NBTTagCompound tagCompound = new NBTTagCompound();
        writeToNBT(tagCompound);
        return tagCompound;
    }

    public void cureAll(EntityLivingBase entity)
    {
        cardiacArrestTicks = cardiacRecovery = strokeIntensity = strokeRecovery = 0;
        timeBreathingSmoke = 0;
        influences.clear();
        anyActiveDrugs = false;
        for (Drug drug : drugs.values())
        {
            if (!drug.isLocked())
            {
                drug.reset(entity, this);
                if (drug instanceof DrugSimple)
                    ((DrugSimple) drug).setActiveValue(0);
            }
            anyActiveDrugs |= drug.getActiveValue() > 0;
        }
        speedModifierDirty = hasChanges = true;
    }

    public void wakeUp(EntityLivingBase entity)
    {
        // Alcohol may cause a hangover, so clear the previous night's fatigue first.
        Drug fatigue = getDrug("SleepDeprivation");
        if (fatigue != null)
            fatigue.onWakeUp(entity, this);
        boolean active = false;
        for (Drug drug : drugs.values())
        {
            if (drug != fatigue)
                drug.onWakeUp(entity, this);
            if (drug.getActiveValue() > 0.0)
                active = true;
        }
        influences.clear();

        hasChanges = true;
        anyActiveDrugs = active;
        speedModifierDirty = true;
    }

    public void receiveChatMessage(EntityLivingBase entity, String message)
    {
        hallucinationManager.receiveChatMessage(entity, message);
    }

    public float getSpeedModifier(EntityLivingBase entity)
    {
        float modifier = 1.0F;
        if (anyActiveDrugs)
            for (Drug drug : getAllDrugs())
                modifier *= drug.speedModifier();

        return Math.max(0, modifier - getCardiacArrestProgress() * 0.25f);
    }

    public float getDigSpeedModifier(EntityLivingBase entity)
    {
        if (!anyActiveDrugs)
            return 1.0F;

        float modifier = 1.0F;
        for (Drug drug : getAllDrugs())
            modifier *= drug.digSpeedModifier();

        return modifier;
    }

    public EntityPlayer.EnumStatus getDrugSleepStatus()
    {
        if (!anyActiveDrugs)
            return null;

        for (Drug drug : getAllDrugs())
        {
            EntityPlayer.EnumStatus status = drug.getSleepStatus();
            if (status != null)
                return status;
        }

        return null;
    }

    public float getSoundMultiplier()
    {
        if (!anyActiveDrugs)
            return 1.0F;

        float modifier = 1.0F;
        for (Drug drug : getAllDrugs())
            modifier *= drug.soundVolumeModifier();

        return modifier;
    }

    public float[] getDigitalEffectPixelResize()
    {
        return digitalEffectPixelRescale;
    }

    public void changeDrugModifierMultiply(EntityLivingBase entity, IAttribute attribute, double value)
    {
        // 2: ret *= 1.0 + value
        changeDrugModifier(entity, attribute, value - 1.0, 2);
    }

    public void changeDrugModifier(EntityLivingBase entity, IAttribute attribute, double value, int mode)
    {
        changeDrugModifier(entity.getAttributeMap(), attribute, value, mode);
    }

    static void changeDrugModifier(BaseAttributeMap attributes, IAttribute attribute, double value, int mode)
    {
        IAttributeInstance instance = attributes.getAttributeInstance(attribute);
        if (instance == null)
            return;

        AttributeModifier oldModifier = instance.getModifier(drugUUID);
        if (oldModifier != null && oldModifier.getAmount() == value && oldModifier.getOperation() == mode)
            return;

        if (oldModifier != null)
            instance.removeModifier(oldModifier);

        if (value != 0.0)
            instance.applyModifier(new AttributeModifier(drugUUID, "Drug Effects", value, mode));
    }

    // IExtendedEntityProperties

    @Override
    public void saveNBTData(NBTTagCompound compound)
    {
        compound.setTag(EEP_CMP_KEY, createNBTTagCompound());
    }

    @Override
    public void loadNBTData(NBTTagCompound compound)
    {
        readFromNBT(compound.getCompoundTag(EEP_CMP_KEY), true);
    }

    @Override
    public void init(Entity entity, World world)
    {

    }

    @Override
    public void writeUpdateData(ByteBuf buffer, String context, Object... params)
    {
        if ("DrugData".equals(context))
            ByteBufUtils.writeTag(buffer, createNBTTagCompound());
    }

    @Override
    public void readUpdateData(ByteBuf buffer, String context)
    {
        if ("DrugData".equals(context))
            readFromNBT(ByteBufUtils.readTag(buffer), true);
    }
}
