package ivorius.psychedelicraft.items;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import ivorius.psychedelicraft.achievements.PSAchievementList;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.entities.drugs.DrugSideEffects;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public final class SmokingEffects
{
    private static final String CANCER_TICKS = "psychedelicraftCancerTicks";
    private static final DamageSource CANCER = new DamageSource("psCancer").setDamageBypassesArmor().setDamageIsAbsolute();
    private static final Map<EntityVillager, Integer> shakingHeads = new WeakHashMap<>();

    static void exhale(EntityPlayer smoker, DrugInfluence[] effects)
    {
        rollCancer(smoker);
        EntityLivingBase target = findTarget(smoker);
        if (target == null)
            return;

        smoker.triggerAchievement(PSAchievementList.secondhandSmoke);
        DrugProperties properties = DrugProperties.getDrugProperties(target);
        if (properties != null)
        {
            for (DrugInfluence effect : effects)
            {
                DrugInfluence dose = effect.clone();
                dose.setMaxInfluence(dose.getMaxInfluence() * 0.1);
                properties.addToDrug(dose);
            }
            if (target instanceof EntityPlayer && target.getRNG().nextInt(10) == 0)
                rollCancer((EntityPlayer) target);
        }
        if (target instanceof EntityLiving)
            ((EntityLiving) target).playLivingSound();
        if (target instanceof EntityVillager)
            shakingHeads.put((EntityVillager) target, 100);
        else
            target.attackEntityFrom(DamageSource.causePlayerDamage(smoker), 0.1f);
    }

    /** Stop at the first solid block, then pick the nearest entity intersecting the remaining ray. */
    private static EntityLivingBase findTarget(EntityPlayer player)
    {
        Vec3 start = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLookVec();
        Vec3 end = start.addVector(look.xCoord * 3, look.yCoord * 3, look.zCoord * 3);
        // The legacy world ray tracer mutates its first argument as it visits each block.
        MovingObjectPosition block = player.worldObj.rayTraceBlocks(Vec3.createVectorHelper(start.xCoord, start.yCoord, start.zCoord), end);
        if (block != null)
            end = block.hitVec;

        EntityLivingBase nearest = null;
        double distance = start.squareDistanceTo(end);
        AxisAlignedBB area = player.boundingBox.addCoord(look.xCoord * 3, look.yCoord * 3, look.zCoord * 3).expand(1, 1, 1);
        for (Object object : player.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area))
        {
            EntityLivingBase candidate = (EntityLivingBase) object;
            if (candidate == player || !candidate.isEntityAlive() || !candidate.canBeCollidedWith())
                continue;
            float border = candidate.getCollisionBorderSize();
            AxisAlignedBB bounds = candidate.boundingBox.expand(border, border, border);
            if (bounds.isVecInside(start))
                return candidate;

            MovingObjectPosition hit = bounds.calculateIntercept(start, end);
            if (hit != null && start.squareDistanceTo(hit.hitVec) <= distance)
            {
                distance = start.squareDistanceTo(hit.hitVec);
                nearest = candidate;
            }
        }
        return nearest;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END || shakingHeads.isEmpty())
            return;

        Iterator<Map.Entry<EntityVillager, Integer>> iterator = shakingHeads.entrySet().iterator();
        while (iterator.hasNext())
        {
            Map.Entry<EntityVillager, Integer> entry = iterator.next();
            EntityVillager villager = entry.getKey();
            int ticks = entry.getValue();
            if (ticks <= 0 || villager == null || villager.isDead || villager.worldObj.getEntityByID(villager.getEntityId()) != villager)
                iterator.remove();
            else
            {
                villager.rotationYawHead = villager.renderYawOffset + MathHelper.sin(ticks * 0.7f) * 25;
                entry.setValue(ticks - 1);
            }
        }
    }

    private static void rollCancer(EntityPlayer player)
    {
        NBTTagCompound data = player.getEntityData();
        int ticks = data.getInteger(CANCER_TICKS);
        if (ticks > 10)
            data.setInteger(CANCER_TICKS, Math.max(10, ticks - 1 - player.getRNG().nextInt(10)));
        else if (ticks <= 0 && player.getRNG().nextInt(1_000_000_000) == 0)
        {
            data.setInteger(CANCER_TICKS, 10_000 + player.getRNG().nextInt(1000));
            player.triggerAchievement(PSAchievementList.cancer);
        }
    }

    static boolean cure(EntityPlayer player)
    {
        NBTTagCompound data = player.getEntityData();
        if (data.getInteger(CANCER_TICKS) <= 0)
            return false;
        data.removeTag(CANCER_TICKS);
        player.triggerAchievement(PSAchievementList.cure);
        return true;
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone event)
    {
        if (!event.wasDeath)
        {
            int ticks = event.original.getEntityData().getInteger(CANCER_TICKS);
            if (ticks > 0)
                event.entityPlayer.getEntityData().setInteger(CANCER_TICKS, ticks);
        }
    }

    private static float progression(int ticks)
    {
        return ticks > 0 && ticks < 10_000 ? 1 - ticks / 10_000f : 0;
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent event)
    {
        if (event.entityLiving instanceof EntityPlayer && !event.entityLiving.worldObj.isRemote
                && event.source != DamageSource.outOfWorld && event.ammount < Integer.MAX_VALUE)
            event.ammount *= 1 + progression(event.entityLiving.getEntityData().getInteger(CANCER_TICKS));
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event)
    {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.worldObj.isRemote || !player.isEntityAlive())
            return;
        NBTTagCompound data = player.getEntityData();
        int ticks = data.getInteger(CANCER_TICKS);
        if (ticks <= 0)
            return;
        if (--ticks == 0)
        {
            data.removeTag(CANCER_TICKS);
            DrugSideEffects.damage(player, CANCER, Integer.MAX_VALUE);
            return;
        }
        data.setInteger(CANCER_TICKS, ticks);
        if (ticks < 10_000 && player.ticksExisted % 10 == 0)
        {
            float progression = progression(ticks);
            player.addExhaustion(progression);
            FoodStats food = player.getFoodStats();
            if (food.getSaturationLevel() > 0)
            {
                // The 1.7.10 saturation setter is client-only. Preserve all other food data.
                NBTTagCompound tag = new NBTTagCompound();
                food.writeNBT(tag);
                tag.setFloat("foodSaturationLevel", food.getSaturationLevel() * (1 - progression));
                food.readNBT(tag);
            }
        }
    }
}
