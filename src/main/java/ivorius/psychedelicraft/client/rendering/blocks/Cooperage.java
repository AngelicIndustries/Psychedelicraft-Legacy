package ivorius.psychedelicraft.client.rendering.blocks;

import cpw.mods.fml.common.registry.GameRegistry;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import org.lwjgl.opengl.GL11;

/** The vat uses the installed fish barrel's staves and bottom, without its lid. */
public final class Cooperage
{
    private static final float WALL = 1 / 16f;
    static final float RADIUS = .5f - WALL;
    static final float DEPTH = 1 - 2 * WALL;

    private Cooperage() {}

    public static void barrel()
    {
        GL11.glPushMatrix();
        GL11.glTranslated(0, -.5, 0);
        draw(Block.getBlockFromItem(Drinkware.barrel()), 1, false);
        GL11.glPopMatrix();
    }

    public static void vat()
    {
        Block fish = Drinkware.sharedBarrel() ? GameRegistry.findBlock("saltymod", "storage_barrel") : null;
        if (fish != null) draw(fish, 0, true);
        else draw(Drinkware.sharedBarrel() ? Block.getBlockFromItem(Drinkware.barrel()) : Blocks.planks, 1, true);
    }

    private static void draw(Block block, int meta, boolean open)
    {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        GL11.glColor4f(1, 1, 1, 1);
        RenderBlocks r = new RenderBlocks();
        Tessellator t = Tessellator.instance;
        IIcon bottom = block.getIcon(0, meta);
        t.startDrawingQuads();
        r.setRenderBounds(0, 0, 0, 1, 1, 1);
        sides(r, block, meta, 0);
        t.setNormal(0, -1, 0);
        r.renderFaceYNeg(block, -.5, 0, -.5, bottom);
        t.setNormal(0, 1, 0);
        if (open)
        {
            r.renderFaceYPos(block, -.5, WALL - 1, -.5, bottom);
            rim(r, block, bottom, 0, 0, 1, WALL);
            rim(r, block, bottom, 0, 1 - WALL, 1, 1);
            rim(r, block, bottom, 0, WALL, WALL, 1 - WALL);
            rim(r, block, bottom, 1 - WALL, WALL, 1, 1 - WALL);
            // Shift each face to the opposite wall for an inward-facing, continuous texture.
            r.setRenderBounds(0, WALL, 0, 1, 1, 1);
            sides(r, block, meta, 1 - WALL);
        }
        else r.renderFaceYPos(block, -.5, 0, -.5, block.getIcon(1, meta));
        t.draw();
    }

    private static void rim(RenderBlocks r, Block block, IIcon icon, double x, double z, double endX, double endZ)
    {
        r.setRenderBounds(x, 0, z, endX, 1, endZ);
        r.renderFaceYPos(block, -.5, 0, -.5, icon);
    }

    private static void sides(RenderBlocks r, Block block, int meta, double offset)
    {
        Tessellator t = Tessellator.instance;
        t.setNormal(0, 0, -1);
        r.renderFaceZNeg(block, -.5, 0, -.5 + offset, block.getIcon(2, meta));
        t.setNormal(0, 0, 1);
        r.renderFaceZPos(block, -.5, 0, -.5 - offset, block.getIcon(3, meta));
        t.setNormal(-1, 0, 0);
        r.renderFaceXNeg(block, -.5 + offset, 0, -.5, block.getIcon(4, meta));
        t.setNormal(1, 0, 0);
        r.renderFaceXPos(block, -.5 - offset, 0, -.5, block.getIcon(5, meta));
    }
}
