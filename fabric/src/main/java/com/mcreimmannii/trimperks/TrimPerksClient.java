package com.mcreimmannii.trimperks;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

public class TrimPerksClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Add trim perk lines to item tooltips (client only).
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) ->
                TrimPerksTooltips.addTooltip(stack, lines));
    }
}
