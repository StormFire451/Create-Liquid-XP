package dev.liquidxp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class XpDrainPlateBlockEntity extends BlockEntity {
    public static final int CAPACITY = 10000;

    private final FluidTank tank = new FluidTank(CAPACITY, fs -> fs.getFluid().isSame(ModRegistry.LIQUID_XP.get())) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    /** Pipes / tanks can only pull fluid out, nothing can be pushed in. */
    private final IFluidHandler outputOnly = new IFluidHandler() {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int t) { return tank.getFluid(); }
        @Override public int getTankCapacity(int t) { return tank.getCapacity(); }
        @Override public boolean isFluidValid(int t, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return tank.drain(resource, action); }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return tank.drain(maxDrain, action); }
    };

    public XpDrainPlateBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.XP_DRAIN_PLATE_BE.get(), pos, state);
    }

    public IFluidHandler getFluidHandler() {
        return outputOnly;
    }

    public int getFluidAmount() {
        return tank.getFluidAmount();
    }

    public void serverTick(ServerLevel level) {
        int space = tank.getCapacity() - tank.getFluidAmount();
        if (space <= 0) return;
        int rate = Config.DRAIN_PER_TICK.get();

        BlockPos p = getBlockPos();
        // Full block: feet are at y + 1.0 (y + 1.0625 on a carpet), so check the space just above the top face
        AABB box = new AABB(p.getX(), p.getY() + 1.0, p.getZ(), p.getX() + 1, p.getY() + 1.3, p.getZ() + 1);

        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (space <= 0) break;
            if (!player.onGround() || player.isSpectator()) continue;
            int taken = XpUtil.drain(player, Math.min(rate, space));
            if (taken > 0) {
                tank.fill(new FluidStack(ModRegistry.LIQUID_XP.get(), taken), IFluidHandler.FluidAction.EXECUTE);
                space -= taken;
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }
}
