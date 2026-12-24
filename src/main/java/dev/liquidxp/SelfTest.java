package dev.liquidxp;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** Dev only: -Dliquidxp.selftest=true -> checks everything on server start, logs PASS/FAIL, stops the server. */
public final class SelfTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final List<String> failures = new ArrayList<>();

    public static void register() {
        if (Boolean.getBoolean("liquidxp.selftest")) NeoForge.EVENT_BUS.addListener(SelfTest::run);
    }

    private static void check(String name, boolean ok, Object detail) {
        LOG.info("[liquid_xp selftest] {} {} ({})", ok ? "PASS" : "FAIL", name, detail);
        if (!ok) failures.add(name);
    }

    private static void run(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        try {
            var recipes = server.getRecipeManager();
            // 1. Create crushing nugget chance rescaled 0.75 -> 0.75 * 3/111
            var iron = recipes.byKey(ResourceLocation.parse("create:crushing/iron_ore")).orElse(null);
            float chance = -1;
            if (iron != null && iron.value() instanceof ProcessingRecipe<?, ?> r) {
                for (ProcessingOutput o : r.getRollableResults())
                    if (o.getStack().is(XpValues.nugget())) chance = o.getChance();
            }
            check("crushing nugget chance rescaled", Math.abs(chance - 0.75 * 3 / 111.0) < 1e-4, chance);
            // 2. our recipes
            for (String id : new String[]{"liquid_xp:emptying/experience_nugget", "liquid_xp:emptying/experience_block",
                    "liquid_xp:emptying/experience_bottle", "liquid_xp:xp_bottle_filling",
                    ModList.get().isLoaded("createlowheated") ? "liquid_xp:mixing/experience_block_low_heat" : "liquid_xp:mixing/experience_block"}) {
                check("recipe " + id, recipes.byKey(ResourceLocation.parse(id)).isPresent(), "");
            }
            check("fallback heated recipe disabled when low heat present",
                    !ModList.get().isLoaded("createlowheated") || recipes.byKey(ResourceLocation.parse("liquid_xp:mixing/experience_block")).isEmpty(), "");

            // 3. loot modifier: 11100 nuggets -> ~300
            ServerLevel level = server.overworld();
            var mod = new RescaleNuggetsLootModifier(new net.minecraft.world.level.storage.loot.predicates.LootItemCondition[0]);
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
            LootContext ctx = new LootContext.Builder(params).create(java.util.Optional.empty());
            ObjectArrayList<ItemStack> loot = new ObjectArrayList<>();
            for (int i = 0; i < 1110; i++) loot.add(new ItemStack(XpValues.nugget(), 10));
            loot.add(new ItemStack(net.minecraft.world.item.Items.DIAMOND));
            mod.apply(loot, ctx);
            int nuggets = loot.stream().filter(s -> s.is(XpValues.nugget())).mapToInt(ItemStack::getCount).sum();
            check("loot nuggets thinned to ~300 of 11100", nuggets > 220 && nuggets < 380, nuggets);
            check("loot other items untouched", loot.stream().anyMatch(s -> s.is(net.minecraft.world.item.Items.DIAMOND)), "");

            // 4. cauldron fluid handler (pipes / spouts)
            BlockPos pos = new BlockPos(0, 300, 0).offset(0, -20, 0);
            level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            IFluidHandler h;
            int filled;
            BlockState st;
            if (LiquidXP.AMENDMENTS) {
                // with Amendments an empty cauldron takes XP as an Amendments cauldron (AmendmentsSelfTest); test ours directly
                level.setBlockAndUpdate(pos, ModRegistry.XP_CAULDRON.get().defaultBlockState());
            } else {
                h = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
                filled = h == null ? -1 : h.fill(new FluidStack(ModRegistry.LIQUID_XP.get(), 300), IFluidHandler.FluidAction.EXECUTE);
                st = level.getBlockState(pos);
                check("empty cauldron + 300 mB -> 250 mB accepted, level 1", filled == 250
                        && st.is(ModRegistry.XP_CAULDRON.get()) && st.getValue(XpCauldronBlock.LEVEL) == 1, filled + " " + st);
            }
            h = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
            filled = h.fill(new FluidStack(ModRegistry.LIQUID_XP.get(), 5000), IFluidHandler.FluidAction.EXECUTE);
            st = level.getBlockState(pos);
            check("fill to full: 750 more, level 4", filled == 750 && st.getValue(XpCauldronBlock.LEVEL) == 4, filled + " " + st);
            check("heat check without campfire false", !XpCauldronBlock.isHeated(level, pos), "");
            level.setBlockAndUpdate(pos.below(), Blocks.CAMPFIRE.defaultBlockState());
            check("heat check with lit campfire true", XpCauldronBlock.isHeated(level, pos), "");
            level.setBlockAndUpdate(pos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
            check("unlit campfire not heat", !XpCauldronBlock.isHeated(level, pos), "");
            h = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
            FluidStack drained = h.drain(1000, IFluidHandler.FluidAction.EXECUTE);
            check("drain full cauldron 1000 mB -> empty cauldron", drained.getAmount() == 1000 && level.getBlockState(pos).is(Blocks.CAULDRON), drained.getAmount());

            // 5. Supplementaries
            if (ModList.get().isLoaded("supplementaries")) SupplementariesSelfTest.run(level, pos, SelfTest::check);
            if (LiquidXP.AMENDMENTS) AmendmentsSelfTest.run(level, pos, SelfTest::check);
        } catch (Throwable t) {
            LOG.error("[liquid_xp selftest] crashed", t);
            failures.add("exception " + t);
        }
        LOG.info("[liquid_xp selftest] DONE: {}", failures.isEmpty() ? "ALL PASS" : "FAILURES " + failures);
        server.halt(false);
    }

    interface Checker { void check(String name, boolean ok, Object detail); }
}
