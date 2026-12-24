package dev.liquidxp;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Blocks;

public class ModRegistry {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, LiquidXP.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(BuiltInRegistries.FLUID, LiquidXP.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LiquidXP.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LiquidXP.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, LiquidXP.MODID);
    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, LiquidXP.MODID);
    /** Supplementaries jar compat: mB a pipe put in (or took out) that doesn't make a whole 250 mB unit. */
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<net.neoforged.neoforge.fluids.FluidStack>> JAR_BUFFER =
            ATTACHMENTS.register("jar_buffer", () -> net.neoforged.neoforge.attachment.AttachmentType
                    .builder(() -> net.neoforged.neoforge.fluids.FluidStack.EMPTY)
                    .serialize(net.neoforged.neoforge.fluids.FluidStack.OPTIONAL_CODEC).build());
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, LiquidXP.MODID);

    // Liquid XP has deliberately NO placeable block and NO bucket: Create open pipes then
    // run effect handlers (our XP orb spawner) instead of placing a fluid block.
    public static final DeferredHolder<FluidType, FluidType> LIQUID_XP_TYPE = FLUID_TYPES.register("liquid_xp",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid_type.liquid_xp.liquid_xp")
                    .lightLevel(10)
                    .density(800)
                    .viscosity(1500)
                    .temperature(300)
                    .rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LIQUID_XP = FLUIDS.register("liquid_xp",
            () -> new BaseFlowingFluid.Source(fluidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> LIQUID_XP_FLOWING = FLUIDS.register("flowing_liquid_xp",
            () -> new BaseFlowingFluid.Flowing(fluidProperties()));

    private static BaseFlowingFluid.Properties fluidProperties() {
        return new BaseFlowingFluid.Properties(LIQUID_XP_TYPE, LIQUID_XP, LIQUID_XP_FLOWING);
    }

    public static final DeferredBlock<XpDrainPlateBlock> XP_DRAIN_PLATE = BLOCKS.register("xp_drain_plate",
            () -> new XpDrainPlateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> XP_DRAIN_PLATE_ITEM = ITEMS.registerSimpleBlockItem("xp_drain_plate", XP_DRAIN_PLATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<XpDrainPlateBlockEntity>> XP_DRAIN_PLATE_BE =
            BLOCK_ENTITIES.register("xp_drain_plate",
                    () -> BlockEntityType.Builder.of(XpDrainPlateBlockEntity::new, XP_DRAIN_PLATE.get()).build(null));

    /** No item of its own: it is a vanilla cauldron that holds Liquid XP (drops / picks a cauldron). */
    public static final DeferredBlock<XpCauldronBlock> XP_CAULDRON = BLOCKS.register("xp_cauldron",
            () -> new XpCauldronBlock(BlockBehaviour.Properties.ofLegacyCopy(Blocks.CAULDRON)
                    .lightLevel(state -> 3 + 2 * state.getValue(XpCauldronBlock.LEVEL))));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<RescaleNuggetsLootModifier>> RESCALE_NUGGETS =
            LOOT_MODIFIERS.register("rescale_xp_nuggets", () -> RescaleNuggetsLootModifier.CODEC);

    public static void register(IEventBus bus) {
        FLUID_TYPES.register(bus);
        ATTACHMENTS.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        LOOT_MODIFIERS.register(bus);
    }
}
