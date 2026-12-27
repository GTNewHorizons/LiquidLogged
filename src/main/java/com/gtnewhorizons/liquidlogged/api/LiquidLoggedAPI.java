package com.gtnewhorizons.liquidlogged.api;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizons.liquidlogged.api.event.FluidLogEvent;
import com.gtnewhorizons.liquidlogged.internal.WorldFluids;
import com.gtnewhorizons.liquidlogged.internal.fill.PlacementHandler;
import com.gtnewhorizons.liquidlogged.internal.rules.BlockChangeRules;
import com.gtnewhorizons.liquidlogged.internal.rules.HolderRegistry;
import com.gtnewhorizons.liquidlogged.internal.storage.LiquidLoggedSection;
import com.gtnewhorizons.liquidlogged.internal.tick.WorldFluidTicks;

/** Entry point for other mods: read and change the fluid stored inside blocks. */
public final class LiquidLoggedAPI {

    private LiquidLoggedAPI() {}

    /** Returns the stored fluid, or null if none or the access is not a {@link LiquidLoggedBlockAccess}. */
    public static @Nullable Fluid getFluid(IBlockAccess world, int x, int y, int z) {
        return world instanceof LiquidLoggedBlockAccess
            ? ((LiquidLoggedBlockAccess) world).liquidlogged$getFluid(x, y, z)
            : null;
    }

    /** Returns a read-only view of a section's fluids, or null when the section holds none. */
    public static @Nullable SectionFluidsView getSection(ExtendedBlockStorage section) {
        return ((LiquidLoggedSection) section).liquidlogged$get();
    }

    /** Lets {@code predicate} decide for {@code block}; use it for blocks whose code you cannot change. */
    public static void registerPredicate(Block block, FluidHolderPredicate predicate) {
        HolderRegistry.register(block, predicate);
    }

    /** Returns true if the block placed at this position may hold the fluid; false where the chunk is not loaded. */
    public static boolean canHold(World world, int x, int y, int z, Fluid fluid) {
        // world.getBlock would load or even generate the chunk
        return world.blockExists(x, y, z) && HolderRegistry.canHold(world, x, y, z, fluid);
    }

    /** Stores the fluid in the block (null removes it); server side only, returns false if not allowed or cancelled. */
    public static boolean setFluid(World world, int x, int y, int z, @Nullable Fluid fluid) {
        return setFluid(world, x, y, z, fluid, 0);
    }

    /** Use this overload when a custom item chooses its block during placement. */
    public static boolean shouldDeferPlacement(World world, int x, int y, int z) {
        return shouldDeferPlacement(world, x, y, z, null);
    }

    /** Returns true if the client should wait for the server to place a potential fluid holder. */
    public static boolean shouldDeferPlacement(World world, int x, int y, int z, @Nullable Block block) {
        if (!world.isRemote || !world.blockExists(x, y, z)) {
            return false;
        }
        Fluid fluid = PlacementHandler.replacedFluid(world.getBlock(x, y, z), world.getBlockMetadata(x, y, z));
        return fluid != null && (block == null || HolderRegistry.mayHold(block, fluid));
    }

    /** Call on the client after custom removal leaves air to show the stored fluid until the server responds. */
    public static boolean finishRemoval(World world, int x, int y, int z) {
        if (!world.isRemote || !world.blockExists(x, y, z) || world.getBlock(x, y, z) != Blocks.air) {
            return false;
        }
        Fluid fluid = getFluid(world, x, y, z);
        if (fluid == null) {
            return false;
        }
        Block replacement = BlockChangeRules.sourceBlock(fluid);
        if (replacement == null || !world.setBlock(x, y, z, replacement, WorldFluids.level(world, x, y, z), 2)) {
            return false;
        }
        WorldFluids.setClient(world.getChunkFromBlockCoords(x, z), x & 15, y, z & 15, null, 0);
        return true;
    }

    /** Call with a pre-placement snapshot after the server installs the complete holder and before sending updates. */
    public static boolean finishPlacement(World world, BlockSnapshot replaced) {
        if (world.isRemote || world.captureBlockSnapshots
            || world.restoringBlockSnapshots
            || replaced.world != world
            || !world.blockExists(replaced.x, replaced.y, replaced.z)) {
            return false;
        }
        Block oldBlock = replaced.getReplacedBlock();
        Fluid fluid = PlacementHandler.replacedFluid(oldBlock, replaced.meta);
        if (fluid == null || world.getBlock(replaced.x, replaced.y, replaced.z) == oldBlock) {
            return false;
        }
        return setFluid(world, replaced.x, replaced.y, replaced.z, fluid, replaced.meta);
    }

    private static boolean setFluid(World world, int x, int y, int z, @Nullable Fluid fluid, int level) {
        if (world.isRemote) {
            return false;
        }
        if (fluid != null && !canHold(world, x, y, z, fluid)) {
            return false;
        }
        Fluid old = getFluid(world, x, y, z);
        if (old == fluid && WorldFluids.level(world, x, y, z) == level) {
            return true;
        }
        if (MinecraftForge.EVENT_BUS.post(new FluidLogEvent(world, x, y, z, old, fluid))) {
            return false;
        }
        return WorldFluids.setUnchecked(world, x, y, z, fluid, level);
    }

    /** Call after a tile entity changes to remove an unsupported fluid or schedule a flow update. */
    public static void revalidate(World world, int x, int y, int z) {
        if (world.isRemote) return;
        Fluid fluid = getFluid(world, x, y, z);
        if (fluid == null) return;
        if (!canHold(world, x, y, z, fluid)) {
            setFluid(world, x, y, z, null);
        } else {
            WorldFluidTicks.schedule(world, x, y, z, fluid);
        }
    }
}
