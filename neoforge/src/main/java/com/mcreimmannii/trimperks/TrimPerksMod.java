package com.mcreimmannii.trimperks;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;

@Mod(Constants.MOD_ID)
public class TrimPerksMod {

    public TrimPerksMod(IEventBus eventBus) {

        // Use NeoForge to bootstrap the Common mod.
        Constants.LOG.info("Hello NeoForge world!");
        CommonClass.init();

        // Load the shared JSON config from the NeoForge config directory.
        TrimPerksConfig.setConfigDir(FMLPaths.CONFIGDIR.get());
        TrimPerksConfig.load();

        // Game events live on the global NeoForge bus, not on the mod bus.
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onEquipmentChange);
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onPlayerChangedDimension);
        NeoForge.EVENT_BUS.addListener(TrimPerksMod::onPlayerLogout);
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

    private static void onPlayerRespawn(PlayerRespawnEvent event) {
        // Transient modifiers are lost on death; clear the stale count cache and re-apply for
        // the new player entity so perks come back after respawning with keepInventory.
        TrimPerksLogic.forget(event.getEntity());
        TrimPerksLogic.update(event.getEntity());
    }

    private static void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
        // Dimension changes can strip transient attribute modifiers; re-apply perks.
        TrimPerksLogic.forget(event.getEntity());
        TrimPerksLogic.update(event.getEntity());
    }

    private static void onPlayerLogout(PlayerLoggedOutEvent event) {
        // Forget tracked counts so the per-entity cache doesn't grow.
        TrimPerksLogic.forget(event.getEntity());
    }
}
