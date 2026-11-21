package dev.liquidxp;

import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

/** Open pipe end + Liquid XP = XP orbs (1 mB = 1 XP point). */
public class XpPipeEffect implements OpenPipeEffectHandler {
    @Override
    public void apply(Level level, AABB area, FluidStack fluid) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int amount = fluid.getAmount();
        if (amount > 0) {
            ExperienceOrb.award(serverLevel, area.getCenter(), amount);
        }
    }
}
