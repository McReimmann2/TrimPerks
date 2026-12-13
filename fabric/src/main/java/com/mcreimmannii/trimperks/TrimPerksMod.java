package com.mcreimmannii.trimperks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public class TrimPerksMod implements ModInitializer {

    @Override
    public void onInitialize() {

        // Use Fabric to bootstrap the Common mod.
        Constants.LOG.info("Hello Fabric world!");
        CommonClass.init();

        // Load the shared JSON config from the Fabric config directory.
        TrimPerksConfig.setConfigDir(FabricLoader.getInstance().getConfigDir());
        TrimPerksConfig.load();

        // Re-apply the perks whenever a player's worn armor changes.
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
            if (entity instanceof Player player && slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                TrimPerksLogic.update(player);
            }
        });

        // Transient modifiers are not saved, so re-apply them when a player joins.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                TrimPerksLogic.update(handler.getPlayer()));

        // Re-apply perks when a player respawns or changes dimensions (a new world context is created).
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Player player) {
                TrimPerksLogic.update(player);
            }
        });

        // Forget tracked counts when a player leaves so the per-entity cache doesn't grow.
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof Player player) {
                TrimPerksLogic.forget(player);
            }
        });
    }
}
