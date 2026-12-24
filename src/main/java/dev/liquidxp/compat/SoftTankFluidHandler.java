package dev.liquidxp.compat;

import dev.liquidxp.ModRegistry;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Lets Create pipes (and any other pipe) fill and drain a Moonlight soft-fluid tank: Supplementaries jars and
 * Amendments liquid cauldrons. A unit is 250 mB for ordinary liquids and 333.33 mB for Liquid XP
 * (12 units = 4000 XP, 3 units = 1000), see {@link XpJars}.
 * Buffered (jars): any amount moves; what doesn't make a whole unit is kept in a small buffer attached to the block.
 * Unbuffered (cauldrons): only whole units move, because an emptied cauldron turns back into a plain one.
 * Only plain fluids (no data components, e.g. no potions) are moved, so nothing is lost converting.
 */
public final class SoftTankFluidHandler implements IFluidHandler {
    private final BlockEntity be;
    private final Supplier<SoftFluidTank> tank;
    private final BooleanSupplier canUse;
    private final boolean buffered;

    public SoftTankFluidHandler(BlockEntity be, Supplier<SoftFluidTank> tank, BooleanSupplier canUse, boolean buffered) {
        this.be = be; this.tank = tank; this.canUse = canUse; this.buffered = buffered;
    }

    private SoftFluidTank tank() { return tank.get(); }

    private boolean usable() {
        return be.getLevel() != null && !be.isRemoved() && tank() != null && canUse.getAsBoolean();
    }

    /** The vanilla fluid held in the tank's units, or null if empty / not pipeable. */
    private Fluid unitFluid() {
        SoftFluidTank t = tank();
        if (t.isEmpty()) return null;
        SoftFluidStack s = t.getFluid();
        if (XpJars.isXp(s)) return ModRegistry.LIQUID_XP.get();
        if (!s.getComponents().asPatch().isEmpty()) return null;
        Holder<Fluid> f = s.getVanillaFluid();
        return f == null || f.value() == Fluids.EMPTY ? null : f.value();
    }

    private SoftFluidStack soft(Fluid fluid, int units) {
        if (XpJars.isXp(fluid)) return XpJars.stack(be.getLevel().registryAccess(), units);
        SoftFluidStack s = SoftFluidStack.fromFluid(fluid, units, be.getLevel().registryAccess());
        return s == null || s.isEmpty() ? null : s;
    }

    /** The buffer, dropped if it no longer matches what's in the units (e.g. emptied by hand and refilled). */
    private FluidStack buffer() {
        if (!buffered) return FluidStack.EMPTY;
        FluidStack buf = be.getData(ModRegistry.JAR_BUFFER);
        if (buf.isEmpty()) return FluidStack.EMPTY;
        if (!tank().isEmpty()) {
            Fluid f = unitFluid();
            if (f == null || !buf.is(f)) {
                be.setData(ModRegistry.JAR_BUFFER, FluidStack.EMPTY);
                return FluidStack.EMPTY;
            }
        }
        return buf;
    }

    private Fluid currentFluid() {
        Fluid f = unitFluid();
        if (f != null) return f;
        FluidStack buf = buffer();
        return buf.isEmpty() ? null : buf.getFluid();
    }

    private int units() { return tank().isEmpty() ? 0 : tank().getFluidCount(); }

    private int totalMb(Fluid f) {
        return XpJars.mb(units(), XpJars.isXp(f)) + buffer().getAmount();
    }

    private int capacityMb(Fluid f) {
        SoftFluidTank t = tank();
        int units;
        if (t.isEmpty()) {
            // simulate: a tank with an XP capacity (Amendments cauldron) applies it while XP is being added
            SoftFluidStack probe = soft(f, 1);
            units = probe == null ? 0 : t.addFluid(probe.copyWithCount(1_000_000), true);
        } else units = t.getCapacity();
        return XpJars.mb(units, XpJars.isXp(f));
    }

    /** Sets the tank to {@code total} mB of {@code fluid}: whole units in the tank, the rest in the buffer. */
    private void setTotal(Fluid fluid, int total) {
        SoftFluidTank t = tank();
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        boolean xp = XpJars.isXp(fluid);
        int units = XpJars.unitsFloor(total, xp);
        int rest = total - XpJars.mb(units, xp);
        int have = units();
        if (units < have) t.removeFluid(have - units, false);
        else if (units > have) t.addFluid(soft(fluid, units - have), false);
        if (buffered) be.setData(ModRegistry.JAR_BUFFER, rest > 0 ? new FluidStack(fluid, rest) : FluidStack.EMPTY);
        be.setChanged(); // Amendments' cauldron updates its layers (or turns back into a plain cauldron) here
        BlockState now = level.getBlockState(pos);
        level.sendBlockUpdated(pos, now, now, 3);
    }

    @Override public int getTanks() { return 1; }

    @Override
    public FluidStack getFluidInTank(int i) {
        if (!usable()) return FluidStack.EMPTY;
        Fluid f = currentFluid();
        if (f == null) return FluidStack.EMPTY;
        int total = totalMb(f);
        return total <= 0 ? FluidStack.EMPTY : new FluidStack(f, total);
    }

    @Override
    public int getTankCapacity(int i) {
        if (!usable()) return 0;
        Fluid f = currentFluid();
        return f == null ? XpJars.mb(tank().getCapacity(), false) : capacityMb(f);
    }

    private boolean plain(FluidStack fs) { return !fs.isEmpty() && fs.getComponentsPatch().isEmpty(); }

    @Override
    public boolean isFluidValid(int i, FluidStack fs) {
        if (!usable() || !plain(fs)) return false;
        SoftFluidStack s = soft(fs.getFluid(), 1);
        if (s == null) return false;
        Fluid f = currentFluid();
        return f == null ? tank().isEmpty() || tank().isFluidCompatible(s) : f.isSame(fs.getFluid());
    }

    @Override
    public int fill(FluidStack fs, FluidAction action) {
        if (!isFluidValid(0, fs)) return 0;
        Fluid f = fs.getFluid();
        boolean xp = XpJars.isXp(f);
        int total = totalMb(f);
        int target = total + Math.min(fs.getAmount(), capacityMb(f) - total);
        if (!buffered) target = XpJars.mb(XpJars.unitsFloor(target, xp), xp);
        int accept = target - total;
        if (accept <= 0) return 0;
        if (action.execute()) setTotal(f, target);
        return accept;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (!plain(resource)) return FluidStack.EMPTY;
        Fluid f = usable() ? currentFluid() : null;
        if (f == null || !f.isSame(resource.getFluid())) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int max, FluidAction action) {
        if (max <= 0 || !usable()) return FluidStack.EMPTY;
        Fluid f = currentFluid();
        if (f == null) return FluidStack.EMPTY;
        boolean xp = XpJars.isXp(f);
        int total = totalMb(f);
        int target = Math.max(0, total - max);
        if (!buffered) target = XpJars.mb(XpJars.unitsCeil(target, xp), xp);
        int take = total - target;
        if (take <= 0) return FluidStack.EMPTY;
        if (action.execute()) setTotal(f, target);
        return new FluidStack(f, take);
    }
}
