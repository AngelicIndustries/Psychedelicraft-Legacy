package ivorius.psychedelicraft.client;

import ivorius.psychedelicraft.entities.drugs.DrugHallucination;
import ivorius.psychedelicraft.entities.drugs.DrugHallucinationEntity;
import ivorius.psychedelicraft.entities.drugs.DrugHallucinationRastaHead;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.network.HallucinationMessage.Type;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import java.util.List;
import java.util.Random;

public final class Hallucinations
{
    private Hallucinations() {}

    public static void show(EntityPlayer player, Type type, Vec3 position, boolean forced)
    {
        DrugProperties properties = DrugProperties.getDrugProperties(player);
        if (properties == null)
            return;
        List<DrugHallucination> list = properties.hallucinationManager.entities;
        Random random = player.getRNG();
        boolean group = type == Type.MULTIPLE_ENTITY;
        int count = group ? 5 + random.nextInt(11) : 1;
        String species = group ? (random.nextBoolean() ? "Squid" : "Bat") : null;
        if (position == null && (group || forced && type == Type.SINGLE_ENTITY))
        {
            Vec3 look = player.getLookVec();
            position = Vec3.createVectorHelper(player.posX + look.xCoord * 6, player.posY + look.yCoord * 6, player.posZ + look.zCoord * 6);
        }

        for (int i = 0; i < count && list.size() < 64; i++)
        {
            DrugHallucination effect;
            if (type == Type.HOSTILE_VILLAGERS || type == Type.FRIENDLY_ZOMBIES)
            {
                if (properties.hallucinationManager.getNumberOfHallucinations(MobIllusion.class) > 0)
                    return;
                effect = new MobIllusion(player, type == Type.HOSTILE_VILLAGERS, position);
            }
            else if (type == Type.RASTA_HEAD)
            {
                DrugHallucinationRastaHead head = new DrugHallucinationRastaHead(player);
                if (position != null)
                    head.dummyEntity.setPosition(position.xCoord, position.yCoord, position.zCoord);
                effect = head;
            }
            else
            {
                DrugHallucinationEntity apparition = new DrugHallucinationEntity(player, species);
                if (position != null)
                {
                    Entity mob = apparition.entity;
                    mob.setPosition(position.xCoord + (group ? random.nextGaussian() * 2 : 0),
                            position.yCoord + (group ? random.nextGaussian() : 0),
                            position.zCoord + (group ? random.nextGaussian() * 2 : 0));
                    mob.lastTickPosX = mob.posX;
                    mob.lastTickPosY = mob.posY;
                    mob.lastTickPosZ = mob.posZ;
                }
                effect = apparition;
            }
            effect.forced = forced;
            list.add(effect);
        }
    }
}
