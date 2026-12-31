package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.block.BlockSign;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSign;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.Random;

public class BlockJuniperSign extends BlockSign
{
    public static BlockJuniperSign standing;
    public static BlockJuniperSign wall;
    public static Item item;

    private BlockJuniperSign(boolean standing)
    {
        super(SignTile.class, standing);
        setBlockName("juniperSign");
        setHardness(1.0F);
        setStepSound(soundTypeWood);
        disableStats();
    }

    public static void register()
    {
        standing = new BlockJuniperSign(true);
        wall = new BlockJuniperSign(false);
        GameRegistry.registerBlock(standing, null, "juniper_standing_sign");
        GameRegistry.registerBlock(wall, null, "juniper_wall_sign");
        GameRegistry.registerTileEntity(SignTile.class, Psychedelicraft.modBase + "juniper_sign");

        item = new SignItem().setUnlocalizedName("juniperSign").setTextureName(Psychedelicraft.modBase + "juniper_sign");
        item.setCreativeTab(Psychedelicraft.creativeTab);
        GameRegistry.registerItem(item, "juniper_sign");
        // A vanilla shaped recipe takes precedence over Forge's generic plankWood sign recipe.
        GameRegistry.addRecipe(new ItemStack(item, 3), "###", "###", " S ", '#', PSBlocks.juniperPlanks, 'S', Items.stick);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta)
    {
        return PSBlocks.juniperPlanks.getIcon(side, 0);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune)
    {
        return item;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z)
    {
        return item;
    }

    public static class SignTile extends TileEntitySign {}

    private static class SignItem extends ItemSign
    {
        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
        {
            if (side < 1 || side > 5 || stack.stackSize <= 0 || !world.getBlock(x, y, z).getMaterial().isSolid())
                return false;

            ForgeDirection face = ForgeDirection.getOrientation(side);
            x += face.offsetX;
            y += face.offsetY;
            z += face.offsetZ;
            BlockJuniperSign sign = face == ForgeDirection.UP ? standing : wall;
            if (y >= world.getHeight() || !player.canPlayerEdit(x, y, z, side, stack) || !sign.canPlaceBlockAt(world, x, y, z))
                return false;
            if (world.isRemote)
                return true;

            int meta = sign == standing ? MathHelper.floor_double((player.rotationYaw + 180.0F) / 22.5F + 0.5D) & 15 : side;
            if (!world.setBlock(x, y, z, sign, meta, 3))
                return false;

            if (!player.capabilities.isCreativeMode)
                stack.stackSize--;

            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof SignTile && player instanceof EntityPlayerMP)
            {
                // Send the block first so the editor sees our tile instead of creating a temporary oak sign.
                EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
                if (serverPlayer.playerNetServerHandler != null)
                {
                    serverPlayer.playerNetServerHandler.sendPacket(new S23PacketBlockChange(x, y, z, world));
                    player.func_146100_a(tile);
                }
            }
            return true;
        }
    }
}
