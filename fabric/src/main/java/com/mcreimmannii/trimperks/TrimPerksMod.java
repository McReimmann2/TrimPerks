package com.mcreimmannii.trimperks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public class TrimPerksMod implements ModInitializer {

    @Override
    public void onInitialize() {

        // Use Fabric to bootstrap the Common mod.
        Constants.LOG.info("Hello Fabric world!");
        CommonClass.init();

        // Re-apply the perks whenever a player's worn armor changes.
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
            if (entity instanceof Player player && slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                TrimPerksLogic.update(player);
            }
        });

        // Transient modifiers are not saved, so re-apply them when a player joins.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                TrimPerksLogic.update(handler.getPlayer()));
    }
}
