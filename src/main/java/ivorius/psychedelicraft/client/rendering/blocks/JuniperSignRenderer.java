package ivorius.psychedelicraft.client.rendering.blocks;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.BlockJuniperSign;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.model.ModelSign;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public class JuniperSignRenderer extends TileEntitySpecialRenderer
{
    private static final ResourceLocation TEXTURE = new ResourceLocation(Psychedelicraft.MODID, "textures/entity/signs/juniper.png");
    private final ModelSign model = new ModelSign();

    public static void register()
    {
        ClientRegistry.bindTileEntitySpecialRenderer(BlockJuniperSign.SignTile.class, new JuniperSignRenderer());
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks)
    {
        BlockJuniperSign.SignTile sign = (BlockJuniperSign.SignTile) tile;
        boolean standing = sign.getBlockType() == BlockJuniperSign.standing;
        int meta = sign.getBlockMetadata();
        // GuiEditSign applies wall rotation to every block except the vanilla standing sign.
        boolean preview = x == -0.5 && y == -0.75 && z == -0.5 && Minecraft.getMinecraft().currentScreen instanceof GuiEditSign;
        float angle = standing && !preview ? meta * 22.5F : wallAngle(meta);

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
        GL11.glRotatef(-angle, 0, 1, 0);
        if (!standing)
            GL11.glTranslatef(0, -5F / 16, -7F / 16);

        bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glScalef(2F / 3, -2F / 3, -2F / 3);
        model.signStick.showModel = standing;
        model.renderSign();
        GL11.glPopMatrix();

        FontRenderer font = func_147498_b();
        GL11.glTranslatef(0, 1F / 3, 0.07F * 2 / 3);
        GL11.glScalef(1F / 90, -1F / 90, 1F / 90);
        GL11.glNormal3f(0, 0, -1F / 90);
        GL11.glDepthMask(false);
        for (int i = 0; i < sign.signText.length; i++)
        {
            String line = sign.signText[i];
            if (i == sign.lineBeingEdited)
                line = "> " + line + " <";
            font.drawString(line, -font.getStringWidth(line) / 2, i * 10 - 20, 0);
        }
        GL11.glDepthMask(true);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    private static float wallAngle(int meta)
    {
        switch (meta)
        {
            case 2: return 180;
            case 4: return 90;
            case 5: return -90;
            default: return 0;
        }
    }
}
