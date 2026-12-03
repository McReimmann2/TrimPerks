package com.mcreimmannii.trimperks;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(Constants.MOD_ID)
public class TrimPerksMod {

    public TrimPerksMod() {

        // Use Forge to bootstrap the Common mod.
        Constants.LOG.info("Hello Forge world!");
        CommonClass.init();

        // Game events live on the global Forge bus, not on the mod bus.
        MinecraftForge.EVENT_BUS.addListener(TrimPerksMod::onEquipmentChange);
        MinecraftForge.EVENT_BUS.addListener(TrimPerksMod::onPlayerLogin);
        MinecraftForge.EVENT_BUS.addListener(TrimPerksMod::onTooltip);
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
