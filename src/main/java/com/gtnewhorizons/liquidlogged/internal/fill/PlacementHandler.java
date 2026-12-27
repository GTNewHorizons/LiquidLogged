package com.gtnewhorizons.liquidlogged.internal.fill;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.IFluidBlock;

public final class PlacementHandler {

    private PlacementHandler() {}

    public static @Nullable Fluid replacedFluid(Block replaced, int meta) {
        if (replaced == Blocks.water || replaced == Blocks.flowing_water) {
            return FluidRegistry.WATER;
        }
        if (replaced == Blocks.lava || replaced == Blocks.flowing_lava) {
            return FluidRegistry.LAVA;
        }
        if (meta != 0 && !(replaced instanceof BlockFluidClassic)) return null;
        return replaced instanceof IFluidBlock fluidBlock ? fluidBlock.getFluid() : null;
    }

    static @Nullable Fluid sourceFluid(Block replaced, int meta) {
        return meta == 0 ? replacedFluid(replaced, meta) : null;
    }
}
