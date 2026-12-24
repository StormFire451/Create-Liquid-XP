package dev.liquidxp;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Global loot modifier: each Nugget of Experience in any generated loot (chests, mobs, archaeology...) survives
 * with probability 3/111, so the expected XP of every loot table stays what it was at 3 XP per nugget.
 */
public class RescaleNuggetsLootModifier extends LootModifier {
    public static final MapCodec<RescaleNuggetsLootModifier> CODEC =
            RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, RescaleNuggetsLootModifier::new));

    public RescaleNuggetsLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!Config.RESCALE_NUGGET_SOURCES.get()) return loot;
        var nugget = XpValues.nugget();
        RandomSource random = context.getRandom();
        for (int i = loot.size() - 1; i >= 0; i--) {
            ItemStack stack = loot.get(i);
            if (!stack.is(nugget)) continue;
            int kept = 0;
            for (int n = 0; n < stack.getCount(); n++) {
                if (random.nextDouble() < XpValues.NUGGET_SOURCE_SCALE) kept++;
            }
            if (kept == 0) loot.remove(i);
            else stack.setCount(kept);
        }
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
