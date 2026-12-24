package dev.liquidxp;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** One density for every form of XP in the pack. Recipes in data/ use the same numbers. */
public final class XpValues {
    /** 1 mB of Liquid XP = 1 XP point. */
    public static final int MB_PER_XP = 1;
    public static final int NUGGET_XP = 111;
    public static final int BLOCK_XP = 1000;
    /** What a Create Nugget of Experience was worth before (Create gives 3 XP per nugget). */
    public static final int CREATE_DEFAULT_NUGGET_XP = 3;
    /** Chance multiplier for anything that drops nuggets, so the average XP from each source stays the same. */
    public static final double NUGGET_SOURCE_SCALE = (double) CREATE_DEFAULT_NUGGET_XP / NUGGET_XP;

    /** Supplementaries / Moonlight count soft fluids in "bottles" of a fixed 250 mB. */
    public static final int MB_PER_SOFT_FLUID_UNIT = 250;
    /** A full 12-unit Supplementaries jar of Liquid XP (3 units = 1000 XP, see compat.XpJars). */
    public static final int JAR_XP = 4000;
    /** XP cauldron: 4 levels of 250 mB = one bucket = one Block of Experience. */
    public static final int CAULDRON_LEVELS = 4;
    public static final int CAULDRON_MB = 1000;

    public static final ResourceLocation NUGGET_ID = ResourceLocation.fromNamespaceAndPath("create", "experience_nugget");
    public static final ResourceLocation BLOCK_ID = ResourceLocation.fromNamespaceAndPath("create", "experience_block");

    public static Item nugget() { return BuiltInRegistries.ITEM.get(NUGGET_ID); }
    public static Item block() { return BuiltInRegistries.ITEM.get(BLOCK_ID); }

    private XpValues() {}
}
