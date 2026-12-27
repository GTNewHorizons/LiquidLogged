package com.gtnewhorizons.liquidlogged.internal.flow;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.gtnewhorizons.liquidlogged.LiquidLogged;
import com.gtnewhorizons.liquidlogged.api.IFluidHolder;
import com.gtnewhorizons.liquidlogged.api.LiquidLoggedAPI;
import com.gtnewhorizons.liquidlogged.api.event.FluidLogEvent;
import com.gtnewhorizons.liquidlogged.internal.WorldFluids;
import com.gtnewhorizons.liquidlogged.internal.rules.FaceSolidity;
import com.gtnewhorizons.liquidlogged.internal.rules.HolderRegistry;
import com.gtnewhorizons.liquidlogged.internal.rules.VanillaHolders;
import com.gtnewhorizons.liquidlogged.mixins.early.minecraft.AccessorBlockLiquid;

/** Updates vanilla liquids stored inside other blocks. */
public final class LoggedFlow {

    private static final ForgeDirection[] SIDEWAYS = { ForgeDirection.WEST, ForgeDirection.EAST, ForgeDirection.NORTH,
        ForgeDirection.SOUTH };

    private static final Set<String> WARNED = Collections.synchronizedSet(new HashSet<>());

    private LoggedFlow() {}

    /** Recalculates and spreads the stored fluid at (x, y, z). */
    public static void tick(World world, int x, int y, int z, Fluid fluid) {
        BlockFluidClassic forge = fluid.getBlock() instanceof BlockFluidClassic block ? block : null;
        Block flowing = forge != null ? forge : flowingBlock(fluid);
        if (flowing == null) {
            if (WARNED.add(fluid.getName())) {
                LiquidLogged.LOG.warn(
                    "Stored fluid '{}' has no supported flow rules; it does not flow out of blocks",
                    fluid.getName());
            }
            return;
        }
        FlowAccess flow = (FlowAccess) flowing;
        int quanta = flow.liquidlogged$quanta();
        int dy = flow.liquidlogged$verticalStep();
        int step = FlowLevels.step(fluid == FluidRegistry.LAVA, world.provider.isHellWorld);
        int level = WorldFluids.level(world, x, y, z);
        boolean verticalSupply = forge != null && hasVerticalSupply(world, forge, x, y, z, dy);
        if (level != 0) {
            int next = -1;
            if (LiquidLoggedAPI.canHold(world, x, y, z, fluid)) {
                if (forge == null) next = incomingLevel(world, x, y, z, fluid, step);
                else next = verticalSupply ? 1 : classicLevel(world, forge, x, y, z, dy, quanta);
            }
            if (next < 0) {
                WorldFluids.setUnchecked(world, x, y, z, null);
                return;
            }
            if (next != level && !WorldFluids.setUnchecked(world, x, y, z, fluid, next)) return;
            level = next;
        }
        int ny = y + dy;
        int vertical = forge != null ? 1 : level | 8;
        if (canPass(world, x, y, z, dy < 0 ? ForgeDirection.DOWN : ForgeDirection.UP)) {
            if (isHolder(world, x, ny, z)) {
                if (tryFill(world, fluid, x, ny, z, vertical)) return;
            } else if (flow.liquidlogged$canFlowInto(world, x, ny, z)) {
                if (fluid == FluidRegistry.LAVA && world.getBlock(x, ny, z)
                    .getMaterial() == Material.water) {
                    world.setBlock(x, ny, z, Blocks.stone);
                    ((AccessorBlockLiquid) flowing).liquidlogged$fizz(world, x, ny, z);
                } else {
                    flow.liquidlogged$flowInto(world, x, ny, z, vertical);
                }
                return;
            }
            if (level != 0 && (forge != null ? forge.getQuantaValue(world, x, ny, z) > 0
                : neighbourLevel(world, fluid, x, y, z, ForgeDirection.DOWN) >= 0)) return;
        }
        int out = forge != null ? FlowLevels.classic(level, quanta) : FlowLevels.fromSide(level, step);
        if (out < 0 || forge == null && out >= 8) return;
        if (verticalSupply) out = 1;
        boolean[] dirs = flow.liquidlogged$optimalFlowDirections(world, x, y, z);
        for (int i = 0; i < SIDEWAYS.length; i++) {
            ForgeDirection d = SIDEWAYS[i];
            if (!dirs[i] || !canPass(world, x, y, z, d)) continue;
            int nx = x + d.offsetX;
            int nz = z + d.offsetZ;
            if (isHolder(world, nx, y, nz)) {
                tryFill(world, fluid, nx, y, nz, out);
            } else {
                flow.liquidlogged$flowInto(world, nx, y, nz, out);
            }
        }
    }

    private static boolean tryFill(World world, Fluid fluid, int x, int y, int z, int level) {
        return LiquidLoggedAPI.canHold(world, x, y, z, fluid) && flowIntoHolder(world, fluid, x, y, z, level);
    }

    private static boolean hasVerticalSupply(World world, BlockFluidClassic block, int x, int y, int z, int dy) {
        return block.getQuantaValue(world, x, y - dy, z) > 0 && canPassBetween(world, x, y, z, x, y - dy, z);
    }

    private static int classicLevel(World world, BlockFluidClassic block, int x, int y, int z, int dy, int quanta) {
        int next = -1;
        for (ForgeDirection side : SIDEWAYS) {
            if (!canPass(world, x, y, z, side)) continue;
            int nx = x + side.offsetX;
            int nz = z + side.offsetZ;
            if (hasVerticalSupply(world, block, nx, y, nz, dy)) return 1;
            int candidate = FlowLevels.classic(quanta - block.getQuantaValue(world, nx, y, nz), quanta);
            if (candidate == 1) return 1;
            if (candidate > 0 && (next < 0 || candidate < next)) next = candidate;
        }
        return next;
    }

    private static int incomingLevel(World world, int x, int y, int z, Fluid fluid, int step) {
        int above = neighbourLevel(world, fluid, x, y, z, ForgeDirection.UP);
        if (above >= 0) {
            return above | 8;
        }
        int next = 8;
        for (ForgeDirection side : SIDEWAYS) {
            int level = neighbourLevel(world, fluid, x, y, z, side);
            if (level >= 0) {
                next = Math.min(next, FlowLevels.fromSide(level, step));
            }
        }
        return next < 8 ? next : -1;
    }

    private static int neighbourLevel(World world, Fluid fluid, int x, int y, int z, ForgeDirection side) {
        if (!canPass(world, x, y, z, side)) {
            return -1;
        }
        int nx = x + side.offsetX;
        int ny = y + side.offsetY;
        int nz = z + side.offsetZ;
        if (LiquidLoggedAPI.getFluid(world, nx, ny, nz) == fluid) {
            return WorldFluids.level(world, nx, ny, nz);
        }
        Block neighbour = world.getBlock(nx, ny, nz);
        if (neighbour != fluid.getBlock() && neighbour != flowingBlock(fluid)) return -1;
        return world.getBlockMetadata(nx, ny, nz);
    }

    public static boolean canEnterHolder(World world, Fluid fluid, int x, int y, int z, int nx, int ny, int nz) {
        if (!LiquidLoggedAPI.canHold(world, nx, ny, nz, fluid)) {
            return false;
        }
        Fluid stored = LiquidLoggedAPI.getFluid(world, nx, ny, nz);
        return (stored == null || stored == fluid && WorldFluids.level(world, nx, ny, nz) > 0)
            && canPassBetween(world, x, y, z, nx, ny, nz);
    }

    public static boolean canStrengthen(World world, Fluid fluid, int x, int y, int z, int level) {
        Fluid stored = LiquidLoggedAPI.getFluid(world, x, y, z);
        if (stored == null) {
            return true;
        }
        if (stored != fluid) {
            return false;
        }
        int old = WorldFluids.level(world, x, y, z);
        return FlowLevels.stronger(old, level, fluid == FluidRegistry.WATER || fluid == FluidRegistry.LAVA);
    }

    public static boolean flowIntoHolder(World world, Fluid fluid, int x, int y, int z, int level) {
        if (!canStrengthen(world, fluid, x, y, z, level)) {
            return false;
        }
        Fluid stored = LiquidLoggedAPI.getFluid(world, x, y, z);
        if (stored == null && MinecraftForge.EVENT_BUS.post(new FluidLogEvent(world, x, y, z, null, fluid))) {
            return false;
        }
        return WorldFluids.setUnchecked(world, x, y, z, fluid, level);
    }

    /** Returns the flowing vanilla block for water and lava, null for other fluids. */
    public static @Nullable Block flowingBlock(Fluid fluid) {
        if (fluid == FluidRegistry.WATER) {
            return Blocks.flowing_water;
        }
        if (fluid == FluidRegistry.LAVA) {
            return Blocks.flowing_lava;
        }
        return null;
    }

    /** Returns false if the face between (x, y, z) and its neighbour in {@code dir} is closed on either side. */
    public static boolean canPass(IBlockAccess world, int x, int y, int z, ForgeDirection dir) {
        return !isSideClosed(world, x, y, z, dir)
            && !isSideClosed(world, x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, dir.getOpposite());
    }

    /** Returns true if the stored fluid in neighbour (nx, ny, nz) must not feed cell (x, y, z) through their face. */
    public static boolean isClosedStoredNeighbour(IBlockAccess world, int x, int y, int z, int nx, int ny, int nz) {
        return LiquidLoggedAPI.getFluid(world, nx, ny, nz) != null && !canPassBetween(world, x, y, z, nx, ny, nz);
    }

    public static boolean canPassBetween(IBlockAccess world, int x, int y, int z, int nx, int ny, int nz) {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (x + d.offsetX == nx && y + d.offsetY == ny && z + d.offsetZ == nz) {
                return canPass(world, x, y, z, d);
            }
        }
        return false;
    }

    /** Returns true if the block in the cell closes the given side to fluid flow. */
    public static boolean isSideClosed(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        return isSideClosed(world, x, y, z, side, false);
    }

    /** Returns true if the block hides the stored fluid's face on that side when drawn. */
    public static boolean isSideCoveredForRender(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        return isSideClosed(world, x, y, z, side, true);
    }

    private static boolean isSideClosed(IBlockAccess world, int x, int y, int z, ForgeDirection side,
        boolean forRender) {
        Block block = world.getBlock(x, y, z);
        // Leaves (including other mods') stop flow but are see-through; 26.2 still draws the water inside them
        if (block instanceof BlockLeaves) {
            return !forRender;
        }
        if (VanillaHolders.isVanillaHolder(block)) {
            return FaceSolidity.isSolid(shapeOf(block), world.getBlockMetadata(x, y, z), side);
        }
        // Fluid is drawn inside a see-through block; flow stays closed by the checks below
        if (forRender && !block.isOpaqueCube()) {
            return false;
        }
        if (block instanceof IFluidHolder) {
            return !((IFluidHolder) block).isFluidPassable(world, x, y, z, side);
        }
        return block.isSideSolid(world, x, y, z, side);
    }

    private static FaceSolidity.Shape shapeOf(Block block) {
        if (block instanceof BlockStairs) {
            return FaceSolidity.Shape.STAIRS;
        }
        if (block instanceof BlockSlab) {
            return FaceSolidity.Shape.SLAB;
        }
        if (block instanceof BlockLeaves) {
            return FaceSolidity.Shape.LEAVES;
        }
        if (block instanceof BlockTrapDoor) {
            return FaceSolidity.Shape.TRAPDOOR;
        }
        return FaceSolidity.Shape.OTHER;
    }

    /** Returns true if flowing fluid must not wash this block away, because it may hold a fluid. */
    public static boolean isHolder(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return HolderRegistry.mayHold(block, FluidRegistry.WATER) || LiquidLoggedAPI.getFluid(world, x, y, z) != null;
    }
}
