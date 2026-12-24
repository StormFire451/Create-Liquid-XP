package dev.liquidxp;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Cauldron of Liquid XP: 4 levels of 250 mB (= one 1000 mB bucket). Registered as NeoForge cauldron fluid content,
 * so pipes, spouts and Supplementaries faucets fill / drain it (and empty vanilla cauldrons) in 250 mB steps.
 * Honeycomb on a full one with a lit campfire underneath makes a Block of Experience.
 */
public class XpCauldronBlock extends AbstractCauldronBlock {
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 1, XpValues.CAULDRON_LEVELS);
    public static final MapCodec<XpCauldronBlock> CODEC = simpleCodec(XpCauldronBlock::new);
    public static final CauldronInteraction.InteractionMap INTERACTIONS = CauldronInteraction.newInteractionMap("liquid_xp");
    /** Blocks under the cauldron that count as heat; lit-state is checked when the block has a LIT property. */
    public static final TagKey<Block> HEAT_SOURCES =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(LiquidXP.MODID, "xp_cauldron_heat_sources"));

    public XpCauldronBlock(Properties properties) {
        super(properties, INTERACTIONS);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 1));
    }

    public static void registerInteractions() {
        INTERACTIONS.map().put(Items.HONEYCOMB, XpCauldronBlock::honeycomb);
    }

    private static ItemInteractionResult honeycomb(BlockState state, Level level, BlockPos pos, Player player,
                                                   InteractionHand hand, ItemStack stack) {
        return tryMakeBlock(state.getValue(LEVEL) >= XpValues.CAULDRON_LEVELS, level, pos, player, stack);
    }

    /** Honeycomb on a cauldron of Liquid XP (ours or Amendments'): full + heated -> Block of Experience, cauldron emptied. */
    public static ItemInteractionResult tryMakeBlock(boolean full, Level level, BlockPos pos, Player player, ItemStack stack) {
        if (!full) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.liquid_xp.cauldron_not_full"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (!isHeated(level, pos)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.liquid_xp.cauldron_needs_heat"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide) {
            stack.consume(1, player);
            ItemStack result = new ItemStack(XpValues.block());
            if (!player.getInventory().add(result)) player.drop(result, false);
            level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            level.playSound(null, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6F, 0.8F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** With Amendments installed, any XP cauldron (made by a pipe, spout or faucet) becomes an Amendments liquid cauldron. */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!level.isClientSide && LiquidXP.AMENDMENTS) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (LiquidXP.AMENDMENTS) dev.liquidxp.compat.AmendmentsCompat.convert(level, pos, state.getValue(LEVEL));
    }

    public static boolean isHeated(LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (!below.is(HEAT_SOURCES)) return false;
        return !below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT);
    }

    @Override
    protected MapCodec<? extends AbstractCauldronBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    public boolean isFull(BlockState state) {
        return state.getValue(LEVEL) == XpValues.CAULDRON_LEVELS;
    }

    @Override
    protected double getContentHeight(BlockState state) {
        return (4.0 + 11.0 * state.getValue(LEVEL) / XpValues.CAULDRON_LEVELS) / 16.0;
    }

    @Override
    protected boolean canReceiveStalactiteDrip(Fluid fluid) {
        return false;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LEVEL);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.CAULDRON);
    }
}
