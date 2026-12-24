package dev.liquidxp;

import net.minecraft.world.entity.player.Player;

/** Exact vanilla XP maths so 1 XP point = 1 mB with no rounding drift. */
public class XpUtil {
    /** Total XP points needed to reach the start of the given level. */
    public static int totalForLevel(int level) {
        if (level <= 16) return level * level + 6 * level;
        if (level <= 31) return (int) Math.round(2.5 * level * level - 40.5 * level + 360);
        return (int) Math.round(4.5 * level * level - 162.5 * level + 2220);
    }

    /** XP points needed to go from this level to the next. */
    public static int toNextLevel(int level) {
        if (level >= 30) return 112 + (level - 30) * 9;
        if (level >= 15) return 37 + (level - 15) * 5;
        return 7 + level * 2;
    }

    public static int getTotal(Player player) {
        return totalForLevel(player.experienceLevel)
                + Math.round(player.experienceProgress * toNextLevel(player.experienceLevel));
    }

    public static void setTotal(Player player, int total) {
        if (total < 0) total = 0;
        // Start near the answer instead of counting up from 0 (matters for players with thousands of levels).
        int level = Math.max(0, (int) Math.floor((162.5 + Math.sqrt(Math.max(0, 162.5 * 162.5 - 18 * (2220 - total)))) / 9.0) - 2);
        if (total < totalForLevel(32)) level = 0;
        while (level > 0 && totalForLevel(level) > total) level--;
        while (totalForLevel(level + 1) <= total) level++;
        int remainder = total - totalForLevel(level);
        player.experienceLevel = level;
        player.totalExperience = total;
        player.experienceProgress = (float) remainder / (float) toNextLevel(level);
    }

    /** Removes up to {@code max} XP points from the player; returns how many were actually removed. */
    public static int drain(Player player, int max) {
        int total = getTotal(player);
        int taken = Math.min(max, total);
        if (taken <= 0) return 0;
        setTotal(player, total - taken);
        return taken;
    }
}
