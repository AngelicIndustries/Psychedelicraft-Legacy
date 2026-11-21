/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.fluids;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

/**
 * Created by lukas on 29.10.14.
 */
public class FluidSimple extends Fluid implements FluidWithIconSymbolRegistering, TranslucentFluid
{
    protected String symbolIconName;
    @SideOnly(Side.CLIENT)
    protected IIcon symbolIcon;

    protected String flowingIconName;
    protected String stillIconName;

    protected int color;

    public FluidSimple(String fluidName)
    {
        super(fluidName);
    }

    public String getSymbolIconName()
    {
        return symbolIconName;
    }

    public void setSymbolIconName(String symbolIconName)
    {
        this.symbolIconName = symbolIconName;
    }

    public String getFlowingIconName()
    {
        return flowingIconName;
    }

    public void setFlowingIconName(String flowingIconName)
    {
        this.flowingIconName = flowingIconName;
    }

    public String getStillIconName()
    {
        return stillIconName;
    }

    public void setStillIconName(String stillIconName)
    {
        this.stillIconName = stillIconName;
    }

    /**
     * Forge tints a fluid's texture with this, as WAILA's fluid bars and other mods' tanks do. These textures already
     * have their colour, so a fluid with one stays untinted. The liquid's own colour is {@link #getLiquidColor}.
     */
    @Override
    public int getColor()
    {
        return stillIcon != null ? 0xffffffff : color;
    }

    /** The liquid's colour, for the white liquid drawn in cups and bottles and for liquids without a texture. */
    public int getLiquidColor(FluidStack stack)
    {
        return color;
    }

    /** The liquid colour of any fluid. Fluids from other mods follow Forge's colour. */
    public static int liquidColor(FluidStack stack)
    {
        Fluid fluid = stack.getFluid();
        return fluid instanceof FluidSimple ? ((FluidSimple) fluid).getLiquidColor(stack) : fluid.getColor(stack);
    }

    public void setColor(int color)
    {
        this.color = color;
    }

    @Override
    public IIcon getIconSymbol(FluidStack fluidStack, int textureType)
    {
        return textureType == TEXTURE_TYPE_ITEM ? symbolIcon : null;
    }

    @Override
    public void registerIcons(IIconRegister iconRegister, int textureType)
    {
        if (textureType == TEXTURE_TYPE_ITEM)
            symbolIcon =  symbolIconName != null ? iconRegister.registerIcon(symbolIconName) : null;

        if (textureType == TEXTURE_TYPE_BLOCK)
        {
            flowingIcon = flowingIconName != null ? iconRegister.registerIcon(flowingIconName) : null;
            stillIcon = stillIconName != null ? iconRegister.registerIcon(stillIconName) : null;
        }
    }
}
