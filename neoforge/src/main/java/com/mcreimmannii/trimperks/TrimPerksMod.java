package com.mcreimmannii.trimperks;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@Mod(Constants.MOD_ID)
public class TrimPerksMod {

    public TrimPerksMod(IEventBus eventBus) {

        // Use NeoForge to bootstrap the Common mod.
        Constants.LOG.info("Hello NeoForge world!");
        CommonClass.init();

        // Game events live on the global NeoForge bus, not on the mod bus.
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onEquipmentChange);
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onTooltip);
    }

    // Fired on the client only.
    private static void onTooltip(ItemTooltipEvent event) {
        TrimPerksTooltips.addTooltip(event.getItemStack(), event.getToolTip());
    }

    private static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        // Only armor slots matter, and only for players.
        if (event.getEntity() instanceof Player player && event.getSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            TrimPerksLogic.update(player);
        }
    }

    private static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // Transient modifiers are not saved, so re-apply them when a player joins.
        TrimPerksLogic.update(event.getEntity());
    }
}
