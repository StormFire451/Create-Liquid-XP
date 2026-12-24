package dev.liquidxp;

import dev.liquidxp.compat.XpJars;
import net.mehvahdjukaar.moonlight.api.fluids.FluidOffer;
import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.mehvahdjukaar.supplementaries.common.block.blocks.FaucetBlock;
import net.mehvahdjukaar.supplementaries.common.block.tiles.FaucetBlockTile;
import net.mehvahdjukaar.supplementaries.common.block.tiles.JarBlockTile;
import net.mehvahdjukaar.supplementaries.reg.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

final class SupplementariesSelfTest {
    static int layersAt(ServerLevel level, BlockPos pos) {
        if (LiquidXP.AMENDMENTS) return AmendmentsSelfTest.units(level, pos);
        var st = level.getBlockState(pos);
        return st.is(dev.liquidxp.ModRegistry.XP_CAULDRON.get()) ? st.getValue(XpCauldronBlock.LEVEL) : 0;
    }

    static void run(ServerLevel level, BlockPos pos, SelfTest.Checker c) {
        var reg = level.registryAccess();
        var lxp = dev.liquidxp.ModRegistry.LIQUID_XP.get();
        var EXEC = IFluidHandler.FluidAction.EXECUTE;
        var SIM = IFluidHandler.FluidAction.SIMULATE;
        SoftFluidStack xp = XpJars.stack(reg, 1);
        c.check("XP soft fluid exists", XpJars.isXp(xp), xp);
        c.check("liquid_xp maps to the XP soft fluid", XpJars.isXp(SoftFluidStack.fromFluid(lxp, 1, reg)),
                SoftFluidStack.fromFluid(lxp, 1, reg).getHolder().getRegisteredName());
        var asForge = net.mehvahdjukaar.moonlight.api.fluids.platform.SoftFluidStackImpl.toForgeFluid(xp.copyWithCount(12));
        c.check("Moonlight converts 12 XP units -> 4000 mB liquid_xp", asForge.is(lxp) && asForge.getAmount() == 4000, asForge.getAmount());
        var back = net.mehvahdjukaar.moonlight.api.fluids.platform.SoftFluidStackImpl.fromForgeFluid(new FluidStack(lxp, 1000), reg);
        c.check("Moonlight converts 1000 mB liquid_xp -> 3 XP units", XpJars.isXp(back) && back.getCount() == 3, back.getCount());
        var water = net.mehvahdjukaar.moonlight.api.fluids.platform.SoftFluidStackImpl.fromForgeFluid(new FluidStack(Fluids.WATER, 1000), reg);
        c.check("water still 250 mB per unit", water.getCount() == 4, water.getCount());
        c.check("unit math: 1/2/3/11/12 units = 333/666/1000/3666/4000",
                XpJars.mb(1, true) == 333 && XpJars.mb(2, true) == 666 && XpJars.mb(3, true) == 1000
                        && XpJars.mb(11, true) == 3666 && XpJars.mb(12, true) == 4000
                        && XpJars.unitsFloor(665, true) == 1 && XpJars.unitsFloor(666, true) == 2 && XpJars.unitsCeil(667, true) == 3, "");
        var fromBottle = SoftFluidStack.fromItem(new ItemStack(Items.EXPERIENCE_BOTTLE), reg);
        c.check("bottle o' enchanting is no longer a jar container", fromBottle == null, fromBottle);

        if (!LiquidXP.AMENDMENTS) {
            var target = new dev.liquidxp.compat.SupplementariesCompat.XpCauldronFaucetTargetAccess();
            level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            Integer used = target.fill(level, pos, level.getBlockState(pos), FluidOffer.of(xp.copyWithCount(1), 1));
            c.check("no Amendments: faucet 1 unit can't make a cauldron", used != null && used == 0, used);
            used = target.fill(level, pos, level.getBlockState(pos), FluidOffer.of(xp.copyWithCount(12), 1));
            var st = level.getBlockState(pos);
            c.check("no Amendments: faucet 3 units (1000 XP) -> full XP cauldron", used != null && used == 3
                    && st.is(dev.liquidxp.ModRegistry.XP_CAULDRON.get()) && st.getValue(XpCauldronBlock.LEVEL) == 4, used + " " + st);
        }

        // Jar: 12 units of XP = 4000 XP, capacity unchanged.
        BlockPos jarPos = pos.above(2);
        level.setBlockAndUpdate(jarPos, ModRegistry.JAR.get().defaultBlockState());
        var jarTank = ((JarBlockTile) level.getBlockEntity(jarPos)).getSoftFluidTank();
        int added = jarTank.addFluid(xp.copyWithCount(20), false);
        c.check("jar holds 12 units of XP", added == 12 && jarTank.getCapacity() == 12, added + " cap=" + jarTank.getCapacity());
        jarTank.clear();

        // Pipes into the jar
        var h = level.getCapability(Capabilities.FluidHandler.BLOCK, jarPos, Direction.DOWN);
        c.check("jar has a fluid handler for pipes", h != null, h);
        if (h != null) {
            int f1 = h.fill(new FluidStack(lxp, 100), EXEC);
            c.check("pipe puts 100 mB XP in an empty jar", f1 == 100 && h.getFluidInTank(0).getAmount() == 100 && jarTank.isEmpty(),
                    f1 + " -> " + h.getFluidInTank(0).getAmount());
            int sim = h.fill(new FluidStack(lxp, 9000), SIM);
            int f2 = h.fill(new FluidStack(lxp, 9000), EXEC);
            c.check("pipe fills XP jar to exactly 4000 = 12 units", sim == 3900 && f2 == 3900 && h.getFluidInTank(0).getAmount() == 4000
                    && jarTank.getFluidCount() == 12 && h.getTankCapacity(0) == 4000, sim + " " + f2 + " units=" + jarTank.getFluidCount() + " cap=" + h.getTankCapacity(0));
            c.check("full XP jar refuses more", h.fill(new FluidStack(lxp, 50), EXEC) == 0, "");
            c.check("full XP jar refuses water", h.fill(new FluidStack(Fluids.WATER, 1000), SIM) == 0, "");
            var d1 = h.drain(30, EXEC);
            c.check("pipe drains 30 mB -> 3970 (11 units + 304 buffered)", d1.getAmount() == 30 && d1.is(lxp)
                    && h.getFluidInTank(0).getAmount() == 3970 && jarTank.getFluidCount() == 11,
                    d1.getAmount() + " left=" + h.getFluidInTank(0).getAmount() + " units=" + jarTank.getFluidCount());
            var d2 = h.drain(new FluidStack(lxp, 99999), EXEC);
            c.check("pipe drains the rest, jar empty", d2.getAmount() == 3970 && jarTank.isEmpty() && h.getFluidInTank(0).isEmpty(), d2.getAmount());
            int w = h.fill(new FluidStack(Fluids.WATER, 9000), EXEC);
            c.check("pipe fills water jar to 3000 (12 x 250)", w == 3000 && jarTank.getFluidCount() == 12, w);
        }
        level.removeBlock(jarPos, false);

        // Faucet: a jar pours into a cauldron a unit at a time (Amendments) or 1000 XP at once (our cauldron).
        BlockPos fpos = pos.offset(3, 2, 0);
        BlockPos cpos = fpos.below();
        BlockPos jpos = fpos.south();
        level.setBlockAndUpdate(cpos, Blocks.CAULDRON.defaultBlockState());
        level.setBlockAndUpdate(jpos, ModRegistry.JAR.get().defaultBlockState());
        var srcTank = ((JarBlockTile) level.getBlockEntity(jpos)).getSoftFluidTank();
        srcTank.addFluid(xp.copyWithCount(12), false);
        level.setBlockAndUpdate(fpos, ModRegistry.FAUCET.get().defaultBlockState()
                .setValue(FaucetBlock.FACING, Direction.NORTH).setValue(FaucetBlock.ENABLED, true).setValue(FaucetBlock.POWERED, false));
        var faucet = (FaucetBlockTile) level.getBlockEntity(fpos);
        Runnable tick = () -> FaucetBlockTile.serverTick(level, fpos, level.getBlockState(fpos), faucet);
        tick.run();
        int l1 = layersAt(level, cpos);
        for (int i = 0; i < 19; i++) tick.run();
        int l1b = layersAt(level, cpos);
        for (int i = 0; i < 2; i++) tick.run();
        int l2 = layersAt(level, cpos);
        for (int i = 0; i < 100; i++) tick.run();
        int lFull = layersAt(level, cpos);
        int left = srcTank.getFluidCount();
        if (LiquidXP.AMENDMENTS) {
            c.check("faucet pours 1 unit, waits, then another", l1 == 1 && l1b == 1 && l2 == 2, l1 + " " + l1b + " " + l2 + " " + level.getBlockState(cpos));
            c.check("faucet fills cauldron to 3 units (1000 XP, shown full), jar 12 -> 9", lFull == 3 && left == 9
                    && level.getBlockState(cpos).getValue(net.mehvahdjukaar.amendments.common.block.LiquidCauldronBlock.LEVEL) == 4,
                    lFull + " jar=" + left + " " + level.getBlockState(cpos));
        } else {
            c.check("faucet pours 1000 XP at once into our cauldron, jar 12 -> 9", l1 == 4 && lFull == 4 && left == 9, l1 + " " + lFull + " jar=" + left);
        }
        level.removeBlock(fpos, false);
        level.removeBlock(jpos, false);
        level.removeBlock(cpos, false);
    }
}
