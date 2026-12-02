package com.gtnewhorizons.liquidlogged.mixins.early.minecraft;

import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.BlockSnapshot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.liquidlogged.api.LiquidLoggedAPI;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(value = ForgeHooks.class, remap = false)
public abstract class MixinForgeHooks {

    @Inject(
        method = "onPlaceItemIntoWorld",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;markAndNotifyBlock(IIILnet/minecraft/world/chunk/Chunk;Lnet/minecraft/block/Block;Lnet/minecraft/block/Block;I)V"))
    private static void liquidlogged$finishPlacement(CallbackInfoReturnable<Boolean> cir,
        @Local BlockSnapshot replaced) {
        LiquidLoggedAPI.finishPlacement(replaced.world, replaced);
    }
}
