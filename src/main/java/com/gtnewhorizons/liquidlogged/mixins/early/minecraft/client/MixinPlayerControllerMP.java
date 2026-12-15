package com.gtnewhorizons.liquidlogged.mixins.early.minecraft.client;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.WorldClient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizons.liquidlogged.api.LiquidLoggedAPI;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(PlayerControllerMP.class)
public abstract class MixinPlayerControllerMP {

    @Inject(
        method = "onPlayerDestroyBlock",
        at = @At(
            value = "INVOKE",
            shift = At.Shift.AFTER,
            target = "Lnet/minecraft/block/Block;onBlockDestroyedByPlayer(Lnet/minecraft/world/World;IIII)V"))
    private void liquidlogged$finishRemoval(int x, int y, int z, int side, CallbackInfoReturnable<Boolean> cir,
        @Local WorldClient world) {
        LiquidLoggedAPI.finishRemoval(world, x, y, z);
    }
}
