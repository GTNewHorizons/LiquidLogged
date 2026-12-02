package com.gtnewhorizons.liquidlogged.mixins.early.minecraft.client;

import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.gtnewhorizons.liquidlogged.api.LiquidLoggedAPI;
import com.gtnewhorizons.liquidlogged.internal.WorldFluids;
import com.gtnewhorizons.liquidlogged.internal.fill.PlacementHandler;
import com.gtnewhorizons.liquidlogged.internal.rules.BlockChangeRules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(PlayerControllerMP.class)
public abstract class MixinPlayerControllerMP {

    // The client removes the block before the server answers; leave the stored fluid behind like the server's
    // rules do, else the cell shows empty until the server's block packet arrives
    @WrapOperation(
        method = "onPlayerDestroyBlock",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/Block;removedByPlayer(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/EntityPlayer;III)Z",
            remap = false))
    private boolean liquidlogged$predictLeftSource(Block block, World world, EntityPlayer player, int x, int y, int z,
        Operation<Boolean> original) {
        Fluid fluid = LiquidLoggedAPI.getFluid(world, x, y, z);
        if (fluid == null) {
            return original.call(block, world, player, x, y, z);
        }
        int level = WorldFluids.level(world, x, y, z);
        boolean removed = original.call(block, world, player, x, y, z);
        if (removed && world.isAirBlock(x, y, z)) {
            WorldFluids.setClient(world.getChunkFromBlockCoords(x, z), x & 15, y, z & 15, null, 0);
            Block fluidBlock = BlockChangeRules.sourceBlock(fluid);
            if (fluidBlock != null) {
                world.setBlock(x, y, z, fluidBlock, level, 3);
            }
        }
        return removed;
    }

    // Forge runs the placement hook with PlaceEvent only on the server; the client calls onItemUse directly
    @WrapOperation(
        method = "onPlayerRightClick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;tryPlaceItemIntoWorld(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;IIIIFFF)Z"))
    private boolean liquidlogged$markPlacement(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
        int side, float hitX, float hitY, float hitZ, Operation<Boolean> original) {
        PlacementHandler.clientPlacing = true;
        try {
            return original.call(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        } finally {
            PlacementHandler.clientPlacing = false;
        }
    }
}
