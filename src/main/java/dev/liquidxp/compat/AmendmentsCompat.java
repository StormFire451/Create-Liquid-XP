package dev.liquidxp.compat;

import dev.liquidxp.ModRegistry;
import dev.liquidxp.XpCauldronBlock;
import dev.liquidxp.XpValues;
import net.mehvahdjukaar.amendments.common.block.LiquidCauldronBlock;
import net.mehvahdjukaar.amendments.common.tile.LiquidCauldronBlockTile;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Amendments: Liquid XP lives in Amendments' liquid cauldron (4 layers = 1000 XP) instead of our own XP cauldron. */
public final class AmendmentsCompat {
    private static net.mehvahdjukaar.amendments.common.block.LiquidCauldronBlock cauldron() {
        return net.mehvahdjukaar.amendments.reg.ModRegistry.LIQUID_CAULDRON.get();
    }

    public static void init() {
        // HIGH: before Amendments tries cauldron crafting with the honeycomb.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, AmendmentsCompat::onRightClickBlock);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                net.mehvahdjukaar.amendments.reg.ModRegistry.LIQUID_CAULDRON_TILE.get(),
                (tile, side) -> new SoftTankFluidHandler(tile, tile::getSoftFluidTank, () -> true, false));
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, be, side) -> emptyCauldronHandler(level, pos),
                net.minecraft.world.level.block.Blocks.CAULDRON);
    }

    public static boolean isXp(SoftFluidTank tank) {
        return !tank.isEmpty() && XpJars.isXp(tank.getFluid());
    }

    /**
     * Replaces a (stray) XP cauldron at {@code pos} with an Amendments liquid cauldron holding the same XP,
     * as whole units; with Amendments, pipes and spouts fill empty cauldrons through {@link #emptyCauldronHandler}
     * so this only meets XP cauldrons from before Amendments was added.
     */
    public static void convert(ServerLevel level, BlockPos pos, int layers) {
        int units = XpJars.unitsFloor(layers * XpValues.MB_PER_SOFT_FLUID_UNIT, true);
        if (units <= 0) { level.setBlock(pos, net.minecraft.world.level.block.Blocks.CAULDRON.defaultBlockState(), 3); return; }
        fillEmpty(level, pos, units);
    }

    /** Turns the (empty) cauldron at {@code pos} into an Amendments liquid cauldron with {@code units} of XP. */
    public static void fillEmpty(Level level, BlockPos pos, int units) {
        level.setBlock(pos, cauldron().defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof LiquidCauldronBlockTile tile) {
            tile.getSoftFluidTank().setFluid(XpJars.stack(level.registryAccess(), units));
            tile.setChanged();
        }
    }

    /**
     * Pipes and spouts on an empty vanilla cauldron: Liquid XP goes in as an Amendments cauldron in whole units
     * (333/333/334 mB, 1000 = full); anything else is handled exactly as NeoForge normally does.
     */
    public static net.neoforged.neoforge.fluids.capability.IFluidHandler emptyCauldronHandler(Level level, BlockPos pos) {
        var vanilla = new net.neoforged.neoforge.fluids.capability.wrappers.CauldronWrapper(level, pos);
        return new net.neoforged.neoforge.fluids.capability.IFluidHandler() {
            @Override public int getTanks() { return vanilla.getTanks(); }
            @Override public net.neoforged.neoforge.fluids.FluidStack getFluidInTank(int t) { return vanilla.getFluidInTank(t); }
            @Override public int getTankCapacity(int t) { return vanilla.getTankCapacity(t); }
            @Override public boolean isFluidValid(int t, net.neoforged.neoforge.fluids.FluidStack fs) {
                return XpJars.isXp(fs.getFluid()) || vanilla.isFluidValid(t, fs);
            }
            @Override public int fill(net.neoforged.neoforge.fluids.FluidStack fs, FluidAction action) {
                if (!XpJars.isXp(fs.getFluid())) return vanilla.fill(fs, action);
                if (!fs.getComponentsPatch().isEmpty() || !level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CAULDRON)) return 0;
                int units = Math.min(XpJars.XP_UNITS_PER_BLOCK, XpJars.unitsFloor(fs.getAmount(), true));
                if (units <= 0) return 0;
                if (action.execute()) fillEmpty(level, pos, units);
                return XpJars.mb(units, true);
            }
            @Override public net.neoforged.neoforge.fluids.FluidStack drain(net.neoforged.neoforge.fluids.FluidStack r, FluidAction a) { return vanilla.drain(r, a); }
            @Override public net.neoforged.neoforge.fluids.FluidStack drain(int max, FluidAction a) { return vanilla.drain(max, a); }
        };
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.HONEYCOMB)) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LiquidCauldronBlock)) return;
        if (!(level.getBlockEntity(pos) instanceof LiquidCauldronBlockTile tile) || !isXp(tile.getSoftFluidTank())) return;
        SoftFluidTank tank = tile.getSoftFluidTank();
        boolean full = XpJars.mb(tank.getFluidCount(), true) >= XpValues.CAULDRON_MB;
        ItemInteractionResult r = XpCauldronBlock.tryMakeBlock(full, level, pos, event.getEntity(), stack);
        event.setCanceled(true);
        event.setCancellationResult(r.result());
    }

    private AmendmentsCompat() {}
}
