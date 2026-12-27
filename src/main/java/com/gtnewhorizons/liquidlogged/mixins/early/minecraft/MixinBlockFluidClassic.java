package com.gtnewhorizons.liquidlogged.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.gtnewhorizons.liquidlogged.internal.client.RenderHooks;
import com.gtnewhorizons.liquidlogged.internal.flow.FlowAccess;
import com.gtnewhorizons.liquidlogged.internal.flow.LoggedFlow;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(BlockFluidClassic.class)
public abstract class MixinBlockFluidClassic extends BlockFluidBase implements FlowAccess {

    protected MixinBlockFluidClassic(Fluid fluid, Material material) {
        super(fluid, material);
    }

    @Shadow(remap = false)
    protected abstract boolean[] getOptimalFlowDirections(World world, int x, int y, int z);

    @Shadow(remap = false)
    protected abstract void flowIntoBlock(World world, int x, int y, int z, int meta);

    @WrapOperation(
        method = "updateTick",
        at = @At(
            value = "INVOKE",
            remap = false,
            target = "Lnet/minecraftforge/fluids/BlockFluidClassic;getLargerQuanta(Lnet/minecraft/world/IBlockAccess;IIII)I"))
    private int liquidlogged$sideSupply(BlockFluidClassic block, IBlockAccess world, int nx, int ny, int nz, int best,
        Operation<Integer> original, @Local(argsOnly = true, ordinal = 0) int x,
        @Local(argsOnly = true, ordinal = 2) int z) {
        if (LoggedFlow.isClosedStoredNeighbour(world, x, ny, z, nx, ny, nz)) return best;
        return original.call(block, world, nx, ny, nz, best);
    }

    @WrapOperation(
        method = "updateTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBlock(III)Lnet/minecraft/block/Block;"))
    private Block liquidlogged$verticalSupply(World world, int nx, int ny, int nz, Operation<Block> original,
        @Local(argsOnly = true, ordinal = 0) int x, @Local(argsOnly = true, ordinal = 1) int y,
        @Local(argsOnly = true, ordinal = 2) int z) {
        Block block = original.call(world, nx, ny, nz);
        if (ny != y - densityDir) return block;
        if ((nx != x || nz != z) && LoggedFlow.isClosedStoredNeighbour(world, x, y, z, nx, y, nz))
            return net.minecraft.init.Blocks.air;
        if (LoggedFlow.isClosedStoredNeighbour(world, nx, y, nz, nx, ny, nz)) return block;
        return RenderHooks.blockOrFluid(world, nx, ny, nz, block);
    }

    @Override
    public int liquidlogged$verticalStep() {
        return densityDir;
    }

    @Override
    public int liquidlogged$quanta() {
        return quantaPerBlock;
    }

    @Override
    public boolean liquidlogged$canFlowInto(World world, int x, int y, int z) {
        return canDisplace(world, x, y, z);
    }

    @Override
    public boolean[] liquidlogged$optimalFlowDirections(World world, int x, int y, int z) {
        return getOptimalFlowDirections(world, x, y, z).clone();
    }

    @Override
    public void liquidlogged$flowInto(World world, int x, int y, int z, int meta) {
        flowIntoBlock(world, x, y, z, meta);
    }

    @WrapOperation(
        method = "updateTick",
        at = @At(
            value = "INVOKE",
            remap = false,
            target = "Lnet/minecraftforge/fluids/BlockFluidClassic;canDisplace(Lnet/minecraft/world/IBlockAccess;III)Z"))
    private boolean liquidlogged$vertical(BlockFluidClassic block, IBlockAccess access, int x, int y, int z,
        Operation<Boolean> original) {
        if (access instanceof World world && LoggedFlow.isHolder(world, x, y, z)) {
            return LoggedFlow.canEnterHolder(world, getFluid(), x, y - densityDir, z, x, y, z)
                && LoggedFlow.canStrengthen(world, getFluid(), x, y, z, 1);
        }
        return original.call(block, access, x, y, z);
    }

    @WrapOperation(
        method = "updateTick",
        at = @At(
            value = "INVOKE",
            remap = false,
            target = "Lnet/minecraftforge/fluids/BlockFluidClassic;flowIntoBlock(Lnet/minecraft/world/World;IIII)V"))
    private void liquidlogged$enter(BlockFluidClassic block, World world, int nx, int ny, int nz, int meta,
        Operation<Void> original, @Local(argsOnly = true, ordinal = 0) int x,
        @Local(argsOnly = true, ordinal = 1) int y, @Local(argsOnly = true, ordinal = 2) int z) {
        if (!LoggedFlow.isHolder(world, nx, ny, nz)) {
            original.call(block, world, nx, ny, nz, meta);
        } else
            if (world.getBlock(x, y, z) == block && LoggedFlow.canEnterHolder(world, getFluid(), x, y, z, nx, ny, nz)) {
                LoggedFlow.flowIntoHolder(world, getFluid(), nx, ny, nz, meta);
            }
    }

    @WrapOperation(
        method = { "getOptimalFlowDirections", "calculateFlowCost" },
        remap = false,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/BlockFluidClassic;canFlowInto(Lnet/minecraft/world/IBlockAccess;III)Z"))
    private boolean liquidlogged$route(BlockFluidClassic block, IBlockAccess access, int nx, int ny, int nz,
        Operation<Boolean> original, @Local(argsOnly = true, ordinal = 0) int x,
        @Local(argsOnly = true, ordinal = 1) int y, @Local(argsOnly = true, ordinal = 2) int z) {
        if (access instanceof World world) {
            if (ny != y) {
                x = nx;
                z = nz;
            }
            if (LoggedFlow.isHolder(world, nx, ny, nz))
                return LoggedFlow.canEnterHolder(world, getFluid(), x, y, z, nx, ny, nz);
            if (LoggedFlow.isHolder(world, x, y, z) && !LoggedFlow.canPassBetween(world, x, y, z, nx, ny, nz))
                return false;
        }
        return original.call(block, access, nx, ny, nz);
    }

    @WrapOperation(
        method = "getQuantaValue",
        remap = false,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/IBlockAccess;getBlock(III)Lnet/minecraft/block/Block;",
            remap = true))
    private Block liquidlogged$fluidAsBlock(IBlockAccess world, int x, int y, int z, Operation<Block> original) {
        return RenderHooks.blockOrFluid(world, x, y, z, original.call(world, x, y, z));
    }

    @WrapOperation(
        method = "getQuantaValue",
        remap = false,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/IBlockAccess;getBlockMetadata(III)I", remap = true))
    private int liquidlogged$fluidAsSource(IBlockAccess world, int x, int y, int z, Operation<Integer> original) {
        return RenderHooks.metaOrFluidLevel(world, x, y, z, original.call(world, x, y, z));
    }
}
