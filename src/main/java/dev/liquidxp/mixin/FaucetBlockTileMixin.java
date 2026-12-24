package dev.liquidxp.mixin;

import net.mehvahdjukaar.moonlight.api.fluids.FluidOffer;
import net.mehvahdjukaar.supplementaries.common.block.tiles.FaucetBlockTile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A faucet pours into a cauldron one layer (one unit) at a time instead of filling it in one go.
 * The faucet waits 20 ticks per unit it moved, so a cauldron fills over ~4 seconds rather than instantly.
 */
@Mixin(value = FaucetBlockTile.class, remap = false)
public abstract class FaucetBlockTileMixin {
    @ModifyVariable(method = "tryFillingBlockBelow", at = @At("HEAD"), argsOnly = true)
    private FluidOffer liquid_xp$oneLayerIntoCauldrons(FluidOffer offer) {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || offer == null || offer.fluid().isEmpty()) return offer;
        if (!(level.getBlockState(self.getBlockPos().below()).getBlock() instanceof AbstractCauldronBlock)) return offer;
        int step = Math.max(1, offer.minAmount());
        // Without Amendments, XP goes into our own cauldron a whole 1000 XP (3 units) at a time.
        if (!dev.liquidxp.LiquidXP.AMENDMENTS && dev.liquidxp.compat.XpJars.isXp(offer.fluid()))
            step = Math.max(step, dev.liquidxp.compat.XpJars.XP_UNITS_PER_BLOCK);
        if (offer.fluid().getCount() <= step) return offer;
        return FluidOffer.of(offer.fluid().copyWithCount(step), offer.minAmount());
    }
}
