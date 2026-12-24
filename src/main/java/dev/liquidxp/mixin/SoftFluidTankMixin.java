package dev.liquidxp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.liquidxp.compat.XpCapTank;
import dev.liquidxp.compat.XpJars;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidTank;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tanks given an XP capacity report it while they hold (or are receiving) Liquid XP. Used for Amendments'
 * cauldron: 3 units of XP = 1000 XP = full, instead of its normal 4.
 */
@Mixin(value = SoftFluidTank.class, remap = false)
public abstract class SoftFluidTankMixin implements XpCapTank {
    @Shadow protected SoftFluidStack fluidStack;

    @Unique private int liquid_xp$xpCap;
    @Unique private boolean liquid_xp$incomingXp;

    @Override public void liquid_xp$setXpCapacity(int units) { liquid_xp$xpCap = units; }

    @ModifyExpressionValue(
            method = {"makeCopy", "getSpace", "isFull", "getHeight", "getComparatorOutput", "fillCount", "getCapacity", "capCapacity"},
            at = @At(value = "FIELD", target = "Lnet/mehvahdjukaar/moonlight/api/fluids/SoftFluidTank;capacity:I", opcode = Opcodes.GETFIELD))
    private int liquid_xp$capacity(int capacity) {
        if (liquid_xp$xpCap <= 0) return capacity;
        return liquid_xp$incomingXp || XpJars.isXp(fluidStack) ? liquid_xp$xpCap : capacity;
    }

    @ModifyExpressionValue(method = "copyContent",
            at = @At(value = "FIELD", target = "Lnet/mehvahdjukaar/moonlight/api/fluids/SoftFluidTank;capacity:I", opcode = Opcodes.GETFIELD))
    private int liquid_xp$copyCapacity(int capacity, @Local(argsOnly = true) SoftFluidTank other) {
        return liquid_xp$xpCap > 0 && XpJars.isXp(other.getFluid()) ? liquid_xp$xpCap : capacity;
    }

    @Inject(method = "addFluid", at = @At("HEAD"))
    private void liquid_xp$addHead(SoftFluidStack stack, boolean simulate, CallbackInfoReturnable<Integer> cir) {
        liquid_xp$incomingXp = liquid_xp$xpCap > 0 && XpJars.isXp(stack) && (fluidStack.isEmpty() || XpJars.isXp(fluidStack));
    }

    @Inject(method = "addFluid", at = @At("RETURN"))
    private void liquid_xp$addReturn(SoftFluidStack stack, boolean simulate, CallbackInfoReturnable<Integer> cir) {
        liquid_xp$incomingXp = false;
    }
}
