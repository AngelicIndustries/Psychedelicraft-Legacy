package ivorius.psychedelicraft.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.util.Vec3;

public class HallucinationMessage implements IMessage
{
    public enum Type { SINGLE_ENTITY, MULTIPLE_ENTITY, RASTA_HEAD, HOSTILE_VILLAGERS, FRIENDLY_ZOMBIES }

    public Type type;
    public Vec3 position;

    public HallucinationMessage() {}

    public HallucinationMessage(Type type, Vec3 position)
    {
        this.type = type;
        this.position = position;
    }

    @Override
    public void toBytes(ByteBuf out)
    {
        out.writeByte(type.ordinal());
        out.writeBoolean(position != null);
        if (position != null)
            out.writeDouble(position.xCoord).writeDouble(position.yCoord).writeDouble(position.zCoord);
    }

    @Override
    public void fromBytes(ByteBuf in)
    {
        int index = in.readUnsignedByte();
        type = index < Type.values().length ? Type.values()[index] : null;
        position = in.readBoolean() ? Vec3.createVectorHelper(in.readDouble(), in.readDouble(), in.readDouble()) : null;
    }

    public static class Handler implements IMessageHandler<HallucinationMessage, IMessage>
    {
        @Override
        public IMessage onMessage(HallucinationMessage message, MessageContext context)
        {
            if (message.type != null)
                Psychedelicraft.proxy.handleClientUpdate(message, context);
            return null;
        }
    }
}
