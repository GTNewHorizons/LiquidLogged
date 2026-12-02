package com.gtnewhorizons.liquidlogged.internal.fill;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.IFluidBlock;

public final class PlacementHandler {

    private PlacementHandler() {}

    public static @Nullable Fluid replacedFluid(Block replaced, int meta) {
        return replaced == Blocks.water || replaced == Blocks.flowing_water ? FluidRegistry.WATER
            : sourceFluid(replaced, meta);
    }

    /** Returns the fluid if the replaced block was a full source, else null. */
    static @Nullable Fluid sourceFluid(Block replaced, int meta) {
        if (replaced == Blocks.water || replaced == Blocks.flowing_water) {
            return meta == 0 ? FluidRegistry.WATER : null;
        }
        if (replaced == Blocks.lava || replaced == Blocks.flowing_lava) {
            return meta == 0 ? FluidRegistry.LAVA : null;
        }
        if (replaced instanceof IFluidBlock) {
            Fluid fluid = ((IFluidBlock) replaced).getFluid();
            // Forge classic fluids use meta 0 for the source block
            return meta == 0 ? fluid : null;
        }
        return null;
    }
}
