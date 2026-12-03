package com.mcreimmannii.trimperks;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Client-side tooltips for trim perks. Loader modules only forward their tooltip event to
 * {@link #addTooltip(ItemStack, List)}.
 *
 * - Trimmed armor: header with worn count; full perk list while holding Shift.
 * - Trim material items (iron ingot, diamond, ...): full perk list, but only while the
 *   smithing table screen is open, so ordinary iron ingots stay untouched.
 */
public final class TrimPerksTooltips {

    private static final Map<Item, String> MATERIAL_ITEMS = Map.of(
            Items.IRON_INGOT, "iron",
            Items.COPPER_INGOT, "copper",
            Items.GOLD_INGOT, "gold",
            Items.LAPIS_LAZULI, "lapis",
            Items.EMERALD, "emerald",
            Items.DIAMOND, "diamond",
            Items.NETHERITE_INGOT, "netherite",
            Items.REDSTONE, "redstone",
            Items.AMETHYST_SHARD, "amethyst",
            Items.QUARTZ, "quartz"
    );

    private static final DecimalFormat NUMBER = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private TrimPerksTooltips() {
    }

    /** Appends trim perk lines to the tooltip of the given stack, if it is relevant. */
    public static void addTooltip(ItemStack stack, List<Component> lines) {
        // 1) Armor that carries a trim.
        Optional<ResourceLocation> trimId = TrimPerksLogic.getTrimMaterialId(stack);
        if (trimId.isPresent()) {
            PerkTable.find(trimId.get()).ifPresent(perks -> addArmorTooltip(perks, lines));
            return;
        }

        // 2) A trim material item, only while the smithing table is open.
        String materialName = MATERIAL_ITEMS.get(stack.getItem());
        if (materialName != null && Minecraft.getInstance().screen instanceof SmithingScreen) {
            PerkTable.findByName(materialName).ifPresent(perks -> lines.addAll(buildLines(perks, -1)));
        }
    }

    private static void addArmorTooltip(PerkTable.MaterialPerks perks, List<Component> lines) {
        Player player = Minecraft.getInstance().player;
        int worn = player == null ? 0 : TrimPerksLogic.countTrimMaterials(player).getOrDefault(perks.material(), 0);

        if (Screen.hasShiftDown()) {
            lines.addAll(buildLines(perks, worn));
        } else {
            lines.add(header(perks, worn));
            lines.add(Component.translatable("tooltip.trimperks.shift").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }

    /** worn = number of matching worn pieces, or -1 to show the plain list without highlighting. */
    private static List<Component> buildLines(PerkTable.MaterialPerks perks, int worn) {
        List<Component> out = new ArrayList<>();
        out.add(header(perks, worn));
        addGroup(out, "tooltip.trimperks.each", perks.perPiece(), worn, 1);
        addGroup(out, "tooltip.trimperks.two", perks.bonus2(), worn, 2);
        addGroup(out, "tooltip.trimperks.four", perks.bonus4(), worn, 4);
        return out;
    }

    private static Component header(PerkTable.MaterialPerks perks, int worn) {
        Component role = Component.translatable("tooltip.trimperks.role." + perks.name());
        Component material = Component.translatable("tooltip.trimperks.material." + perks.name());
        if (worn < 0) {
            return Component.translatable("tooltip.trimperks.header", role, material).withStyle(ChatFormatting.GOLD);
        }
        return Component.translatable("tooltip.trimperks.header_worn", role, material, worn).withStyle(ChatFormatting.GOLD);
    }

    private static void addGroup(List<Component> out, String titleKey, List<PerkTable.Effect> effects, int worn, int needed) {
        if (effects.isEmpty()) {
            return;
        }
        boolean plain = worn < 0;
        boolean active = worn >= needed;

        out.add(Component.translatable(titleKey)
                .withStyle(plain ? ChatFormatting.YELLOW : active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        for (PerkTable.Effect effect : effects) {
            out.add(Component.literal("  ").append(formatEffect(effect))
                    .withStyle(plain ? ChatFormatting.GRAY : active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }

    private static MutableComponent formatEffect(PerkTable.Effect effect) {
        double amount = effect.amount();
        boolean percent = effect.operation() != net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;
        String sign = amount >= 0 ? "+" : "-";
        double shown = Math.abs(percent ? amount * 100.0 : amount);
        String text = sign + NUMBER.format(shown) + (percent ? "%" : "") + " ";
        return Component.literal(text).append(Component.translatable("tooltip.trimperks.attr." + effect.key()));
    }
}
