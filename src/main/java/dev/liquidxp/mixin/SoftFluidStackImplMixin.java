package dev.liquidxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.liquidxp.compat.XpJars;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.mehvahdjukaar.moonlight.api.fluids.platform.SoftFluidStackImpl;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Moonlight's soft fluid <-> FluidStack conversion: Liquid XP is 4000 mB per 12 units, not 250 per unit. */
@Mixin(value = SoftFluidStackImpl.class, remap = false)
public abstract class SoftFluidStackImplMixin {
    @WrapOperation(method = "toForgeFluid(Lnet/mehvahdjukaar/moonlight/api/fluids/SoftFluidStack;)Lnet/neoforged/neoforge/fluids/FluidStack;",
            at = @At(value = "INVOKE", target = "Lnet/mehvahdjukaar/moonlight/api/fluids/platform/SoftFluidStackImpl;bottlesToMB(I)I"))
    private static int liquid_xp$toMb(int units, Operation<Integer> original, @Local(argsOnly = true) SoftFluidStack stack) {
        return XpJars.isXp(stack) ? XpJars.mb(units, true) : original.call(units);
    }

    @WrapOperation(method = "fromForgeFluid(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/mehvahdjukaar/moonlight/api/fluids/SoftFluidStack;",
            at = @At(value = "INVOKE", target = "Lnet/mehvahdjukaar/moonlight/api/fluids/platform/SoftFluidStackImpl;MBtoBottles(I)I"))
    private static int liquid_xp$toUnits(int mb, Operation<Integer> original, @Local(argsOnly = true) FluidStack fs) {
        return XpJars.isXp(fs.getFluid()) ? XpJars.unitsFloor(mb, true) : original.call(mb);
    }
}
