package com.gtnewhorizons.liquidlogged.internal.flow;

import net.minecraft.world.World;

public interface FlowAccess {

    boolean[] liquidlogged$optimalFlowDirections(World world, int x, int y, int z);

    void liquidlogged$flowInto(World world, int x, int y, int z, int meta);

    boolean liquidlogged$canFlowInto(World world, int x, int y, int z);

    default int liquidlogged$verticalStep() {
        return -1;
    }

    default int liquidlogged$quanta() {
        return 0;
    }
}
