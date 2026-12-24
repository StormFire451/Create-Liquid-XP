package dev.liquidxp.compat;

/** Added to Moonlight's SoftFluidTank by mixin: a capacity (in units) used while the tank holds Liquid XP. */
public interface XpCapTank {
    void liquid_xp$setXpCapacity(int units);
}
