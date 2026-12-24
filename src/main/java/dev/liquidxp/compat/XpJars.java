package dev.liquidxp.compat;

import dev.liquidxp.ModRegistry;
import dev.liquidxp.XpValues;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluid;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidRegistry;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;

/**
 * Liquid XP in Moonlight soft-fluid containers (Supplementaries jars, Amendments cauldrons).
 * A full 12-unit jar is 4000 XP, so every 3 units are 1000 XP (1 unit = 333.33 XP).
 * Moonlight converts every other soft fluid at a fixed 250 mB per unit; mixins route its XP conversions through here
 * ({@code SoftFluidStackImplMixin}) or refuse them ({@code FluidsHelperImplMixin}).
 */
public final class XpJars {
    public static final ResourceLocation SOFT_ID = ResourceLocation.fromNamespaceAndPath("moonlight", "experience");
    public static final ResourceKey<SoftFluid> SOFT_KEY = ResourceKey.create(SoftFluidRegistry.KEY, SOFT_ID);
    /** 3 units of XP = 1000 mB = one Block of Experience; 12 units (a jar) = 4000. */
    public static final int XP_UNITS_PER_BLOCK = 3;
    public static final int MB_PER_XP_BLOCK = XpValues.CAULDRON_MB;

    public static boolean isXp(SoftFluidStack stack) {
        return stack != null && !stack.isEmpty() && stack.getHolder().is(SOFT_ID);
    }

    public static boolean isXp(Fluid fluid) {
        return fluid != null && fluid.isSame(ModRegistry.LIQUID_XP.get());
    }

    public static SoftFluidStack stack(HolderLookup.Provider registries, int units) {
        Holder<SoftFluid> h = SoftFluidRegistry.get(registries).get(SOFT_KEY).orElseThrow();
        return SoftFluidStack.of(h, units, DataComponentPatch.EMPTY);
    }

    /** mB (= XP for Liquid XP) in {@code units} soft-fluid units. */
    public static int mb(int units, boolean xp) {
        return xp ? (int) ((long) units * MB_PER_XP_BLOCK / XP_UNITS_PER_BLOCK) : units * XpValues.MB_PER_SOFT_FLUID_UNIT;
    }

    /** Largest whole number of units that fits in {@code mb}. */
    public static int unitsFloor(int mb, boolean xp) {
        if (mb <= 0) return 0;
        if (!xp) return mb / XpValues.MB_PER_SOFT_FLUID_UNIT;
        int u = (int) ((long) mb * XP_UNITS_PER_BLOCK / MB_PER_XP_BLOCK);
        while (mb(u + 1, true) <= mb) u++;
        return u;
    }

    /** Smallest whole number of units holding at least {@code mb}. */
    public static int unitsCeil(int mb, boolean xp) {
        int u = unitsFloor(mb, xp);
        return mb(u, xp) < mb ? u + 1 : u;
    }

    private XpJars() {}
}
