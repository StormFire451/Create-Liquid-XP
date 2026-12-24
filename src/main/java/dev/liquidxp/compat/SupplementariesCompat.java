package dev.liquidxp.compat;

import dev.liquidxp.ModRegistry;
import dev.liquidxp.XpCauldronBlock;
import dev.liquidxp.XpUtil;
import dev.liquidxp.XpValues;
import net.mehvahdjukaar.moonlight.api.fluids.FluidOffer;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidTank;
import net.mehvahdjukaar.supplementaries.common.block.faucet.FaucetBehaviorsManager;
import net.mehvahdjukaar.supplementaries.common.block.faucet.FaucetTarget;
import net.mehvahdjukaar.supplementaries.common.items.components.SoftFluidTankView;
import net.mehvahdjukaar.supplementaries.configs.CommonConfigs;
import net.mehvahdjukaar.supplementaries.reg.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Only loaded when Supplementaries is installed. A full 12-unit jar of XP is 4000 XP (3 units = 1000), see {@link XpJars}.
 * <ul>
 *   <li>Jar on an enchanting table: right-click stores your XP a unit (333.33 XP) at a time, sneak + right-click takes it all back.</li>
 *   <li>Jars connect to pipes ({@link SoftTankFluidHandler}).</li>
 *   <li>Without Amendments: a faucet pours 3 units (1000 XP) from a jar into an empty cauldron, making a full XP cauldron.</li>
 * </ul>
 */
public final class SupplementariesCompat {
    private SupplementariesCompat() {}

    /** Jars get a fluid handler so Create pipes (and other pipes) connect to them directly. */
    public static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                net.mehvahdjukaar.supplementaries.reg.ModRegistry.JAR_TILE.get(), (jar, side) -> new SoftTankFluidHandler(jar, jar::getSoftFluidTank, jar::canInteractWithSoftFluidTank, true));
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SupplementariesCompat::onRightClickBlock);
        // With Amendments, its faucet -> cauldron conversion makes a liquid cauldron of XP instead.
        if (!dev.liquidxp.LiquidXP.AMENDMENTS)
            FaucetBehaviorsManager.addRegisterFaucetInteractions(event -> event.registerInteraction(new XpCauldronFaucetTarget()));
    }

    // ---------------------------------------------------------------- faucet -> cauldron

    static final class XpCauldronFaucetTarget implements FaucetTarget.BlState {
        @Override
        public Integer fill(Level level, BlockPos pos, BlockState state, FluidOffer offer) {
            SoftFluidStack fluid = offer.fluid();
            if (!state.is(ModRegistry.XP_CAULDRON.get()) && !state.is(Blocks.CAULDRON)) return null;
            if (!XpJars.isXp(fluid)) return null;
            // 3 units = 1000 XP = a full cauldron; a cauldron's 250 mB levels don't split a 333 XP unit.
            int units = XpJars.XP_UNITS_PER_BLOCK;
            if (!state.is(Blocks.CAULDRON) || fluid.getCount() < units || units < offer.minAmount()) return 0;
            level.setBlock(pos, ModRegistry.XP_CAULDRON.get().defaultBlockState()
                    .setValue(XpCauldronBlock.LEVEL, XpValues.CAULDRON_LEVELS), 3);
            return units;
        }
    }

    /** For the dev self-test. */
    public static final class XpCauldronFaucetTargetAccess {
        private final XpCauldronFaucetTarget inner = new XpCauldronFaucetTarget();
        public Integer fill(Level level, BlockPos pos, BlockState state, FluidOffer offer) { return inner.fill(level, pos, state, offer); }
    }

    // ---------------------------------------------------------------- jar <-> enchanting table

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() == net.mehvahdjukaar.supplementaries.reg.ModRegistry.JAR_ITEM.get())) return;
        Level level = event.getLevel();
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof EnchantingTableBlock)) return;
        if (!CommonConfigs.Functional.JAR_LIQUIDS.get()) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if (stack.has(ModComponents.MOB_HOLDER_CONTENT.get())
                || !stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).equals(ItemContainerContents.EMPTY)) {
            player.displayClientMessage(Component.translatable("message.liquid_xp.jar_not_empty"), true);
            return;
        }
        var registries = level.registryAccess();
        SoftFluidStack xp = XpJars.stack(registries, 1);
        SoftFluidTankView view = stack.get(ModComponents.SOFT_FLUID_CONTENT.get());
        SoftFluidTank tank = view != null ? view.toMutable()
                : SoftFluidTank.create(CommonConfigs.Functional.JAR_CAPACITY.get(), registries);
        if (!tank.isEmpty() && !XpJars.isXp(tank.getFluid())) {
            player.displayClientMessage(Component.translatable("message.liquid_xp.jar_other_fluid"), true);
            return;
        }

        int have = tank.isEmpty() ? 0 : tank.getFluidCount();
        if (player.isShiftKeyDown()) {
            if (have <= 0) {
                player.displayClientMessage(Component.translatable("message.liquid_xp.jar_empty"), true);
                return;
            }
            tank.removeFluid(have, false);
            player.giveExperiencePoints(XpJars.mb(have, true));
        } else {
            int space = tank.getCapacity() - have;
            int playerXp = XpUtil.getTotal(player);
            int units = Math.min(space, XpJars.unitsFloor(XpJars.mb(have, true) + playerXp, true) - have);
            if (units <= 0) {
                player.displayClientMessage(space <= 0
                        ? Component.translatable("message.liquid_xp.jar_full")
                        : Component.translatable("message.liquid_xp.jar_need_xp", XpJars.mb(have + 1, true) - XpJars.mb(have, true)), true);
                return;
            }
            XpUtil.drain(player, XpJars.mb(have + units, true) - XpJars.mb(have, true));
            tank.addFluid(xp.copyWithCount(units), false);
        }
        writeBack(player, stack, tank);
        level.playSound(null, event.getPos(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        player.displayClientMessage(Component.translatable("message.liquid_xp.jar_contents",
                XpJars.mb(tank.isEmpty() ? 0 : tank.getFluidCount(), true), XpJars.mb(tank.getCapacity(), true)), true);
    }

    private static void writeBack(ServerPlayer player, ItemStack held, SoftFluidTank tank) {
        ItemStack jar = held.getCount() > 1 ? held.copyWithCount(1) : held;
        if (tank.isEmpty()) jar.remove(ModComponents.SOFT_FLUID_CONTENT.get());
        else jar.set(ModComponents.SOFT_FLUID_CONTENT.get(), SoftFluidTankView.of(tank));
        if (jar != held) {
            held.shrink(1);
            if (!player.getInventory().add(jar)) player.drop(jar, false);
        }
    }
}
