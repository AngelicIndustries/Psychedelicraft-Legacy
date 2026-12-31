package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFlowerPot;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;

@SideOnly(Side.CLIENT)
public class RenderPsychePlants implements ISimpleBlockRenderingHandler
{
    @Override
    public int getRenderId() { return HerbPlants.renderId; }

    @Override
    public boolean shouldRender3DInInventory(int modelId) { return false; }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks renderer) {}

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks renderer)
    {
        int meta = world.getBlockMetadata(x, y, z);
        renderer.setRenderBoundsFromBlock(block);
        if (block instanceof BlockPottedPsychePlant)
        {
            renderer.renderBlockFlowerpot((BlockFlowerPot)Blocks.flower_pot, x, y, z);
            renderer.drawCrossedSquares(((BlockPottedPsychePlant)block).plantIcon(meta), x, y + 0.25, z, 0.75f);
            return true;
        }

        renderer.renderStandardBlock(block, x, y, z);
        if (!renderer.hasOverrideBlockTexture())
        {
            int age = HerbPlants.latticeAge(meta);
            double width = 0.11 + age * 0.045;
            if ((meta & 1) == 0)
                renderer.setRenderBounds(0, 0, 0.5 - width, 1, 1, 0.5 + width);
            else
                renderer.setRenderBounds(0.5 - width, 0, 0, 0.5 + width, 1, 1);
            renderer.setOverrideBlockTexture(((BlockMorningGloryLattice)block).stages[age]);
            try
            {
                renderer.renderStandardBlock(block, x, y, z);
            }
            finally
            {
                renderer.clearOverrideBlockTexture();
                renderer.setRenderBoundsFromBlock(block);
            }
        }
        return true;
    }
}
