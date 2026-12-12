package com.gtnewhorizons.liquidlogged.internal.rules;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.Fluid;

import org.junit.jupiter.api.Test;

import com.gtnewhorizons.liquidlogged.api.IFluidHolder;

class HolderRegistryTest {

    private static final Fluid FLUID = new Fluid("test");

    @Test
    void recognizesHolderBeforeItsTileExists() {
        assertTrue(HolderRegistry.mayHold(new Holder(), FLUID));
    }

    @Test
    void checksRegistrationWithoutCallingThePredicate() {
        Block block = new Block(Material.wood) {};
        HolderRegistry.register(
            block,
            (world, x, y, z, holder, meta, fluid) -> {
                throw new AssertionError("The tile entity does not exist yet");
            });
        assertTrue(HolderRegistry.mayHold(block, FLUID));
    }

    private static class Holder extends Block implements IFluidHolder {

        Holder() {
            super(Material.wood);
        }

        @Override
        public boolean canHoldFluid(IBlockAccess world, int x, int y, int z, int meta, Fluid fluid) {
            throw new AssertionError("The tile entity does not exist yet");
        }
    }
}
