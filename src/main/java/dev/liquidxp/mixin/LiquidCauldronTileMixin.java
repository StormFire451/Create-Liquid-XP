package dev.liquidxp.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.liquidxp.compat.XpCapTank;
import dev.liquidxp.compat.XpJars;
import net.mehvahdjukaar.amendments.common.tile.LiquidCauldronBlockTile;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Amendments cauldron: 3 units of Liquid XP (1000 XP) fill it. */
@Mixin(value = LiquidCauldronBlockTile.class, remap = false)
public abstract class LiquidCauldronTileMixin {
    @ModifyReturnValue(method = "createCauldronLiquidTank", at = @At("RETURN"))
    private SoftFluidTank liquid_xp$xpCapacity(SoftFluidTank tank) {
        ((XpCapTank) tank).liquid_xp$setXpCapacity(XpJars.XP_UNITS_PER_BLOCK);
        return tank;
    }
}
