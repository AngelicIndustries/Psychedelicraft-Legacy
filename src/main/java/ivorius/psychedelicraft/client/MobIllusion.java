package ivorius.psychedelicraft.client;

import ivorius.psychedelicraft.entities.drugs.DrugHallucination;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;

/** Change one visible mob's appearance for fifteen seconds, without touching the mob or its AI. */
public final class MobIllusion extends DrugHallucination
{
    private final boolean villager;
    private final Vec3 position;
    private EntityLivingBase original;
    private EntityLivingBase replacement;

    public MobIllusion(EntityPlayer player, boolean villager, Vec3 position)
    {
        super(player);
        this.villager = villager;
        this.position = position;
    }

    @Override
    public int getMaxHallucinations() { return 1; }

    @Override
    public boolean isDead() { return entityTicksAlive >= 300 || original != null && original.isDead; }

    @Override
    public void render(float ticks, float alpha) {}

    void replace(RenderLivingEvent.Pre event, float partialTicks)
    {
        EntityLivingBase mob = event.entity;
        if (original == null)
        {
            if (mob.getClass() != (villager ? EntityVillager.class : EntityZombie.class)
                    || mob.worldObj != playerEntity.worldObj || mob.isInvisibleToPlayer(playerEntity))
                return;
            if (position != null && mob.getDistanceSq(position.xCoord, position.yCoord, position.zCoord) > 4)
                return;
            original = mob;
            replacement = villager ? new EntityZombie(mob.worldObj) : new EntityVillager(mob.worldObj);
        }
        if (original != mob)
            return;

        replacement.copyLocationAndAnglesFrom(mob);
        replacement.rotationYawHead = mob.rotationYawHead;
        replacement.prevRotationYawHead = mob.prevRotationYawHead;
        replacement.renderYawOffset = mob.renderYawOffset;
        replacement.prevRenderYawOffset = mob.prevRenderYawOffset;
        replacement.limbSwing = mob.limbSwing;
        replacement.limbSwingAmount = mob.limbSwingAmount;
        replacement.prevLimbSwingAmount = mob.prevLimbSwingAmount;
        replacement.ticksExisted = mob.ticksExisted;
        RenderManager.instance.renderEntityWithPosYaw(replacement, event.x, event.y, event.z, mob.rotationYaw, partialTicks);
        event.setCanceled(true);
    }
}
