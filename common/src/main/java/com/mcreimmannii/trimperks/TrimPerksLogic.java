package com.mcreimmannii.trimperks;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Loader-independent trim perk logic. The loader modules only call {@link #update(LivingEntity)}
 * when worn armor changes.
 */
public final class TrimPerksLogic {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private TrimPerksLogic() {
    }

    /** Returns the trim material id of an armor piece, e.g. minecraft:diamond, or empty if it has no trim. */
    public static Optional<ResourceLocation> getTrimMaterialId(ItemStack stack) {
        ArmorTrim trim = stack.get(DataComponents.TRIM);
        if (trim == null) {
            return Optional.empty();
        }
        Holder<TrimMaterial> material = trim.material();
        return material.unwrapKey().map(key -> key.location());
    }

    /** Counts how many of the four armor pieces carry each trim material. */
    public static Map<ResourceLocation, Integer> countTrimMaterials(LivingEntity entity) {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            getTrimMaterialId(entity.getItemBySlot(slot)).ifPresent(id -> counts.merge(id, 1, Integer::sum));
        }
        return counts;
    }

    /** Recomputes and applies all trim perks. Call on the server whenever worn armor changes. */
    public static void update(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }

        // 1) Remove every modifier this mod could have added before.
        for (PerkTable.MaterialPerks perks : PerkTable.MATERIALS) {
            for (PerkTable.Effect effect : perks.allEffects()) {
                remove(entity, effect.attribute(), PerkTable.modifierId(perks, effect.key()));
            }
        }

        // 2) Add the effects for the current piece counts.
        Map<ResourceLocation, Integer> counts = countTrimMaterials(entity);
        for (PerkTable.MaterialPerks perks : PerkTable.MATERIALS) {
            int count = counts.getOrDefault(perks.material(), 0);
            if (count == 0) {
                continue;
            }

            // Merge effects with the same key (needed for 3 pieces = hybrid + base).
            Map<String, PerkTable.Effect> merged = new LinkedHashMap<>();
            for (PerkTable.Effect effect : perks.effectsFor(count)) {
                merged.merge(effect.key(), effect, (a, b) ->
                        new PerkTable.Effect(a.key(), a.attribute(), a.amount() + b.amount(), a.operation()));
            }
            for (PerkTable.Effect effect : merged.values()) {
                add(entity, effect, PerkTable.modifierId(perks, effect.key()));
            }
        }

        // Debug output for testing; remove once tooltips exist.
        Constants.LOG.info("Trim update for {}: trim counts = {}", entity.getName().getString(), counts);
    }

    private static void remove(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private static void add(LivingEntity entity, PerkTable.Effect effect, ResourceLocation id) {
        AttributeInstance instance = entity.getAttribute(effect.attribute());
        if (instance != null) {
            instance.addTransientModifier(new AttributeModifier(id, effect.amount(), effect.operation()));
        }
    }
}
