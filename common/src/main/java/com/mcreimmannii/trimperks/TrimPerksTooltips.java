package com.mcreimmannii.trimperks;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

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

    // Item ids are looked up as strings at runtime instead of referencing Items constants, so this
    // also works on versions where a material does not exist yet (e.g. resin before 1.21.4).
    private static final Map<String, String> MATERIAL_ITEMS = Map.ofEntries(
            Map.entry("minecraft:iron_ingot", "iron"),
            Map.entry("minecraft:copper_ingot", "copper"),
            Map.entry("minecraft:gold_ingot", "gold"),
            Map.entry("minecraft:lapis_lazuli", "lapis"),
            Map.entry("minecraft:emerald", "emerald"),
            Map.entry("minecraft:diamond", "diamond"),
            Map.entry("minecraft:netherite_ingot", "netherite"),
            Map.entry("minecraft:redstone", "redstone"),
            Map.entry("minecraft:amethyst_shard", "amethyst"),
            Map.entry("minecraft:quartz", "quartz"),
            Map.entry("minecraft:resin_brick", "resin")
    );

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final DecimalFormat NUMBER = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    private TrimPerksTooltips() {
    }

    /** Appends trim perk lines to the tooltip of the given stack, if it is relevant. */
    public static void addTooltip(ItemStack stack, List<Component> lines) {
        // 1) Armor that carries a trim.
        Optional<ResourceLocation> trimId = TrimPerksLogic.getTrimMaterialId(stack);
        if (trimId.isPresent()) {
            PerkTable.find(trimId.get()).ifPresent(perks -> addArmorTooltip(stack, trimId.get(), perks, lines));
            return;
        }

        // 2) A trim material item, only while the smithing table is open.
        String materialName = MATERIAL_ITEMS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if (materialName != null && Minecraft.getInstance().screen instanceof SmithingScreen) {
            PerkTable.findByName(materialName).ifPresent(perks -> lines.addAll(buildLines(perks, -1)));
        }
    }

    private static void addArmorTooltip(ItemStack stack, ResourceLocation stackTrimId, PerkTable.MaterialPerks perks, List<Component> lines) {
        Player player = Minecraft.getInstance().player;
        int worn = 0;
        if (player != null) {
            // Only show a worn count if this exact stack is worn by the local player. Otherwise
            // (e.g. in a chest, creative inventory, or another entity's armor) show the plain
            // perk list so we don't misreport the local player's count.
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack wornStack = player.getItemBySlot(slot);
                Optional<ResourceLocation> wornTrimId = TrimPerksLogic.getTrimMaterialId(wornStack);
                if (wornStack.getItem() == stack.getItem()
                        && wornTrimId.isPresent()
                        && wornTrimId.get().equals(stackTrimId)) {
                    worn = TrimPerksLogic.countTrimMaterials(player).getOrDefault(perks.material(), 0);
                    break;
                }
            }
        }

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
