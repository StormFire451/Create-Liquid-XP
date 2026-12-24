package dev.liquidxp.mixin;

import dev.liquidxp.compat.XpJars;
import net.mehvahdjukaar.moonlight.api.fluids.FluidOffer;
import net.mehvahdjukaar.moonlight.api.fluids.platform.FluidsHelperImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Moonlight's faucet <-> fluid tank helpers count 250 mB per unit. A unit of Liquid XP is 333.33 XP, so they
 * would create or destroy XP: XP is refused here. Pipes connect to jars and cauldrons directly instead.
 */
@Mixin(value = FluidsHelperImpl.class, remap = false)
public abstract class FluidsHelperImplMixin {
    private static boolean liquid_xp$tankHoldsXp(Level level, BlockPos pos, Direction dir) {
        if (level == null) return false;
        var h = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, dir);
        if (h == null) return false;
        for (int i = 0; i < h.getTanks(); i++) if (XpJars.isXp(h.getFluidInTank(i).getFluid())) return true;
        return false;
    }

    @Inject(method = "getFluidInTank", at = @At("HEAD"), cancellable = true)
    private static void liquid_xp$noXpOut(Level level, BlockPos pos, Direction dir, BlockEntity be, CallbackInfoReturnable<FluidOffer> cir) {
        if (liquid_xp$tankHoldsXp(level, pos, dir)) cir.setReturnValue(null);
    }

    @Inject(method = "extractFluidFromTank", at = @At("HEAD"), cancellable = true)
    private static void liquid_xp$noXpExtract(BlockEntity be, Direction dir, int units, CallbackInfoReturnable<Boolean> cir) {
        if (be != null && liquid_xp$tankHoldsXp(be.getLevel(), be.getBlockPos(), dir)) cir.setReturnValue(false);
    }

    @Inject(method = "fillFluidTank", at = @At("HEAD"), cancellable = true)
    private static void liquid_xp$noXpIn(BlockEntity be, FluidOffer offer, Direction dir, CallbackInfoReturnable<Integer> cir) {
        if (offer != null && XpJars.isXp(offer.fluid())) cir.setReturnValue(0);
    }
}
