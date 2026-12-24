package dev.liquidxp;

import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Scales the chance of every Nugget of Experience output in Create processing recipes (crushing, milling, splashing,
 * any addon that uses Create's recipe classes) by 3/111, so the average XP per recipe is unchanged now that a nugget
 * is worth 111 XP. Runs on the server after every datapack load, before recipes are sent to clients, so JEI shows
 * the new chances. Loot tables are handled by {@link RescaleNuggetsLootModifier}.
 */
@EventBusSubscriber(modid = LiquidXP.MODID)
public class NuggetRescaler {
    private static final Logger LOG = LogUtils.getLogger();
    private static ReloadableServerResources pending;

    /** Marker subclass: already rescaled, never scale twice. */
    static final class ScaledOutput extends ProcessingOutput {
        ScaledOutput(ItemStack stack, float chance) { super(stack, chance); }
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        pending = event.getServerResources();
    }

    /** Fired on the server right after a datapack load finishes (start-up and /reload), before the recipe sync. */
    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD || pending == null) return;
        ReloadableServerResources resources = pending;
        pending = null;
        if (!Config.RESCALE_NUGGET_SOURCES.get()) return;
        try {
            rescale(resources.getRecipeManager().getRecipes());
        } catch (Throwable t) {
            LOG.error("[liquid_xp] Could not rescale Nugget of Experience recipe outputs", t);
        }
    }

    private static Field resultsField;

    @SuppressWarnings("unchecked")
    static void rescale(Iterable<RecipeHolder<?>> recipes) throws ReflectiveOperationException {
        if (resultsField == null) {
            resultsField = ProcessingRecipe.class.getDeclaredField("results");
            resultsField.setAccessible(true);
        }
        var nugget = XpValues.nugget();
        int changed = 0;
        for (RecipeHolder<?> holder : recipes) {
            if (!(holder.value() instanceof ProcessingRecipe<?, ?> recipe)) continue;
            List<ProcessingOutput> results = (List<ProcessingOutput>) resultsField.get(recipe);
            for (int i = 0; i < results.size(); i++) {
                ProcessingOutput out = results.get(i);
                if (out instanceof ScaledOutput) continue;
                ItemStack stack = out.getStack();
                if (!stack.is(nugget)) continue;
                // Expected nuggets = chance * count; keep the expected XP, as one nugget per roll.
                float chance = (float) Math.min(1.0, out.getChance() * stack.getCount() * XpValues.NUGGET_SOURCE_SCALE);
                results.set(i, new ScaledOutput(stack.copyWithCount(1), chance));
                changed++;
            }
        }
        LOG.info("[liquid_xp] Rescaled {} Nugget of Experience outputs in Create processing recipes (x{})",
                changed, String.format("%.4f", XpValues.NUGGET_SOURCE_SCALE));
    }
}
