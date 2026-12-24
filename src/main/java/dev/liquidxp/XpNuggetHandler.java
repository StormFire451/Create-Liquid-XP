package dev.liquidxp;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Replaces Create's Nugget of Experience use (3 XP) with {@link XpValues#NUGGET_XP}. Sneak = whole stack. */
@EventBusSubscriber(modid = LiquidXP.MODID)
public class XpNuggetHandler {
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(XpValues.nugget())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        Player player = event.getEntity();
        int used = player.isShiftKeyDown() ? stack.getCount() : 1;
        int xp = used * XpValues.NUGGET_XP;
        ExperienceOrb.award(level, player.position(), xp);
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                0.5F, 0.8F + level.random.nextFloat() * 0.4F);
        if (!player.getAbilities().instabuild) stack.shrink(used);
    }
}
