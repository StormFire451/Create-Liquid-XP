package dev.liquidxp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class XpDrainPlateBlockEntity extends BlockEntity {
    public static final int CAPACITY = 1500; // 1.5 buckets

    private final FluidTank tank = new FluidTank(CAPACITY, fs -> fs.getFluid().isSame(ModRegistry.LIQUID_XP.get())) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            if (level == null) return;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            // Tell clients so the liquid inside rises/falls; only when the visible level moves a step.
            int step = visualStep(getFluidAmount());
            if (!level.isClientSide && step != lastSyncedStep) {
                lastSyncedStep = step;
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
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

    private static final int VISUAL_STEPS = 88; // 11 px of height x 8
    private int lastSyncedStep = -1;
    /** Client only: the fill level currently drawn, eased toward the real one. */
    public float renderFill = -1;

    private static int visualStep(int amount) {
        return amount <= 0 ? 0 : 1 + (int) ((long) amount * (VISUAL_STEPS - 1) / CAPACITY);
    }

    /** 0..1 */
    public float getFill() {
        return Math.min(1f, tank.getFluidAmount() / (float) CAPACITY);
    }

    public XpDrainPlateBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.XP_DRAIN_PLATE_BE.get(), pos, state);
    }

    public IFluidHandler getFluidHandler() {
        return outputOnly;
    }

    public int getFluidAmount() {
        return tank.getFluidAmount();
    }

    /** Scans for players every few ticks instead of every tick; the drain amount is scaled to match. */
    private static final int SCAN_INTERVAL = 4;

    public void serverTick(ServerLevel level) {
        if ((level.getGameTime() + worldPosition.asLong()) % SCAN_INTERVAL != 0) return;
        int space = tank.getCapacity() - tank.getFluidAmount();
        if (space <= 0) return;
        int rate = Config.DRAIN_PER_TICK.get() * SCAN_INTERVAL;

        BlockPos p = getBlockPos();
        // Feet rest on the 13 px top face (a carpet on top adds 1 px), so check a thin slab just above it.
        double top = p.getY() + XpDrainPlateBlock.HEIGHT;
        AABB box = new AABB(p.getX(), top, p.getZ(), p.getX() + 1, top + 0.3, p.getZ() + 1);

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
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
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
