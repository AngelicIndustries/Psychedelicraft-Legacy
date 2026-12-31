package ivorius.psychedelicraft.commands;

import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.network.HallucinationMessage;
import ivorius.psychedelicraft.network.HallucinationMessage.Type;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.Vec3;

import java.util.List;
import java.util.Locale;

public class CommandHallucinate extends CommandBase
{
    @Override
    public String getCommandName() { return "hallucinate"; }

    @Override
    public String getCommandUsage(ICommandSender sender) { return "commands.hallucinate.usage"; }

    @Override
    public int getRequiredPermissionLevel() { return 2; }

    @Override
    public boolean isUsernameIndex(String[] args, int index) { return args.length == 2 && index == 1; }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args)
    {
        if (args.length == 1)
        {
            String[] names = new String[Type.values().length];
            for (Type type : Type.values())
                names[type.ordinal()] = type.name().toLowerCase(Locale.ROOT);
            return getListOfStringsMatchingLastWord(args, names);
        }
        if (args.length == 2)
            return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
        return null;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args)
    {
        if (args.length != 1 && args.length != 2 && args.length != 4)
            throw new WrongUsageException(getCommandUsage(sender));
        Type type;
        try
        {
            String name = args[0].startsWith(Psychedelicraft.modBase) ? args[0].substring(Psychedelicraft.modBase.length()) : args[0];
            type = Type.valueOf(name.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e)
        {
            throw new WrongUsageException(getCommandUsage(sender));
        }

        EntityPlayerMP player = args.length == 2 ? getPlayer(sender, args[1]) : getCommandSenderAsPlayer(sender);
        Vec3 position = null;
        if (args.length == 4)
        {
            double x = func_110666_a(sender, player.posX, args[1]);
            double y = func_110666_a(sender, player.posY, args[2]);
            double z = func_110666_a(sender, player.posZ, args[3]);
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z))
                throw new WrongUsageException(getCommandUsage(sender));
            position = Vec3.createVectorHelper(x, y, z);
        }
        Psychedelicraft.network.sendTo(new HallucinationMessage(type, position), player);
        sender.addChatMessage(new ChatComponentTranslation("commands.hallucinate.success", player.getCommandSenderName()));
    }
}
