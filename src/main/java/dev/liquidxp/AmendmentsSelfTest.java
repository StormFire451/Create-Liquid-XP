package dev.liquidxp;

import net.mehvahdjukaar.amendments.common.tile.LiquidCauldronBlockTile;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

final class AmendmentsSelfTest {
    static int units(ServerLevel level, BlockPos pos) { return layers(level, pos); }

    static int layers(ServerLevel level, BlockPos pos) {
        var st = level.getBlockState(pos);
        if (st.is(ModRegistry.XP_CAULDRON.get())) return st.getValue(XpCauldronBlock.LEVEL);
        if (level.getBlockEntity(pos) instanceof LiquidCauldronBlockTile t)
            return t.getSoftFluidTank().isEmpty() ? 0 : t.getSoftFluidTank().getFluidCount();
        return 0;
    }

    static void run(ServerLevel level, BlockPos base, SelfTest.Checker c) {
        BlockPos pos = base.offset(6, 0, 0);
        var liquid = net.mehvahdjukaar.amendments.reg.ModRegistry.LIQUID_CAULDRON.get();

        var LEVEL = net.mehvahdjukaar.amendments.common.block.LiquidCauldronBlock.LEVEL;
        var lxp = ModRegistry.LIQUID_XP.get();
        // stray XP cauldron (4 x 250 mB) -> Amendments cauldron with 3 units (1000 XP)
        level.setBlockAndUpdate(pos, ModRegistry.XP_CAULDRON.get().defaultBlockState().setValue(XpCauldronBlock.LEVEL, 4));
        c.check("XP cauldron schedules conversion", level.getBlockTicks().hasScheduledTick(pos, ModRegistry.XP_CAULDRON.get()), "");
        dev.liquidxp.compat.AmendmentsCompat.convert(level, pos, 4);
        var st = level.getBlockState(pos);
        c.check("converted to Amendments cauldron, 3 units, shown full", st.is(liquid) && layers(level, pos) == 3 && st.getValue(LEVEL) == 4,
                st + " units=" + layers(level, pos));
        level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());

        // pipe into an empty vanilla cauldron
        IFluidHandler e = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        int f0 = e == null ? -1 : e.fill(new FluidStack(lxp, 400), IFluidHandler.FluidAction.EXECUTE);
        st = level.getBlockState(pos);
        c.check("pipe 400 mB XP into empty cauldron -> 333 accepted, Amendments cauldron 1 unit (2 layers shown)",
                f0 == 333 && st.is(liquid) && layers(level, pos) == 1 && st.getValue(LEVEL) == 2, f0 + " " + st);
        IFluidHandler w = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.east(3), Direction.UP);
        level.setBlockAndUpdate(pos.east(3), Blocks.CAULDRON.defaultBlockState());
        w = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.east(3), Direction.UP);
        int fw = w == null ? -1 : w.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        c.check("water into empty cauldron still works normally", fw == 1000 && level.getBlockState(pos.east(3)).is(Blocks.WATER_CAULDRON), fw);
        level.setBlockAndUpdate(pos.east(3), Blocks.AIR.defaultBlockState());

        // pipes on an Amendments XP cauldron
        IFluidHandler h = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        c.check("Amendments cauldron uses our pipe handler", h instanceof dev.liquidxp.compat.SoftTankFluidHandler, h);
        if (h != null) {
            int f = h.fill(new FluidStack(lxp, 2000), IFluidHandler.FluidAction.EXECUTE);
            c.check("pipe tops it up: +667 mB -> 3 units = 1000 XP, full", f == 667 && layers(level, pos) == 3
                    && level.getBlockState(pos).getValue(LEVEL) == 4 && h.getTankCapacity(0) == 1000, f + " units=" + layers(level, pos));
            var d = h.drain(400, IFluidHandler.FluidAction.EXECUTE);
            c.check("pipe drain 400 -> top unit 334", d.getAmount() == 334 && layers(level, pos) == 2, d.getAmount());
            d = h.drain(2000, IFluidHandler.FluidAction.EXECUTE);
            c.check("pipe drains the rest 666, cauldron back to plain", d.getAmount() == 666 && level.getBlockState(pos).is(Blocks.CAULDRON),
                    d.getAmount() + " " + level.getBlockState(pos));
        }

        // honeycomb + campfire
        var player = FakePlayerFactory.getMinecraft(level);
        level.setBlockAndUpdate(pos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        dev.liquidxp.compat.AmendmentsCompat.fillEmpty(level, pos, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HONEYCOMB, 2));
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HONEYCOMB, 2));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var ev = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit));
        c.check("honeycomb on full heated XP cauldron -> Block of Experience", ev.isCanceled()
                && level.getBlockState(pos).is(Blocks.CAULDRON) && player.getInventory().countItem(XpValues.block()) == 1
                && player.getMainHandItem().getCount() == 1, level.getBlockState(pos) + " blocks=" + player.getInventory().countItem(XpValues.block()));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        dev.liquidxp.compat.AmendmentsCompat.fillEmpty(level, pos, 3);
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit));
        c.check("no heat -> nothing happens", layers(level, pos) == 3 && player.getMainHandItem().getCount() == 1, layers(level, pos));
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }
}
