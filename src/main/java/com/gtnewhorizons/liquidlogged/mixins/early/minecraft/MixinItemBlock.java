package com.gtnewhorizons.liquidlogged.mixins.early.minecraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.gtnewhorizons.liquidlogged.api.LiquidLoggedAPI;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(ItemBlock.class)
public abstract class MixinItemBlock {

    @WrapOperation(
        method = "onItemUse",
        at = @At(
            value = "INVOKE",
            remap = false,
            target = "Lnet/minecraft/item/ItemBlock;placeBlockAt(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;IIIIFFFI)Z"))
    private boolean liquidlogged$deferFluidPlacement(ItemBlock item, ItemStack stack, EntityPlayer player, World world,
        int x, int y, int z, int side, float hitX, float hitY, float hitZ, int metadata, Operation<Boolean> original) {
        if (LiquidLoggedAPI.shouldDeferPlacement(world, x, y, z, item.field_150939_a)) {
            return true;
        }
        return original.call(item, stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata);
    }
}
