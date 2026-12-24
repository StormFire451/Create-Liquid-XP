package dev.liquidxp.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.liquidxp.compat.XpJars;
import net.mehvahdjukaar.amendments.common.block.ModCauldronBlock;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** An Amendments cauldron with 3 units of XP looks full: units 1/2/3 show as layers 2/3/4. */
@Mixin(value = ModCauldronBlock.class, remap = false)
public abstract class ModCauldronBlockMixin {
    @ModifyArg(method = "updateStateOnFluidChange",
            at = @At(value = "INVOKE", target = "Ljava/lang/Integer;valueOf(I)Ljava/lang/Integer;"))
    private int liquid_xp$xpLayers(int layers, @Local(argsOnly = true) SoftFluidStack fluid) {
        if (!XpJars.isXp(fluid) || layers <= 0) return layers;
        return Math.min(4, (layers * 4 + XpJars.XP_UNITS_PER_BLOCK - 1) / XpJars.XP_UNITS_PER_BLOCK);
    }
}
