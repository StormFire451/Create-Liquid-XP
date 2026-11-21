package dev.liquidxp;

import com.simibubi.create.content.fluids.OpenEndedPipe;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** Open pipe end + Liquid XP = XP orbs (1 mB = 1 XP point). */
public class XpPipeEffect implements OpenEndedPipe.IEffectHandler {
    @Override
    public boolean canApplyEffects(OpenEndedPipe pipe, FluidStack fluid) {
        return fluid.getFluid().isSame(ModRegistry.LIQUID_XP.get());
    }

    @Override
    public void applyEffects(OpenEndedPipe pipe, FluidStack fluid) {
        Level level = pipe.getWorld();
        if (!(level instanceof ServerLevel serverLevel)) return;
        BlockPos pos = pipe.getOutputPos();
        int amount = fluid.getAmount();
        if (amount > 0) {
            ExperienceOrb.award(serverLevel, Vec3.atCenterOf(pos), amount);
        }
    }
}
