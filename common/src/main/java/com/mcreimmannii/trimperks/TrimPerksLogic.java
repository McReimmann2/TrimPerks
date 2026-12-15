package com.mcreimmannii.trimperks;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Loader-independent trim perk logic. The loader modules only call {@link #update(LivingEntity)}
 * when worn armor changes.
 *
 * <p>Updates are diff-based: only materials whose worn-piece count actually changed have their
 * modifiers removed and re-added, instead of tearing down and rebuilding every modifier on every
 * armor swap. Tracked counts are forgotten when an entity leaves via {@link #forget(LivingEntity)}.
 */
public final class TrimPerksLogic {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /** Previous trim-material counts per entity, used for diff-based updates. */
    private static final Map<UUID, Map<ResourceLocation, Integer>> previousCounts = new HashMap<>();

    private TrimPerksLogic() {
    }

    /** Returns the trim material id of an armor piece, e.g. minecraft:diamond, or empty if it has no trim.
     * <p>On 1.20.1 trim data lives in item NBT under the "Trim" compound rather than Data Components. */
    public static Optional<ResourceLocation> getTrimMaterialId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("Trim")) {
            return Optional.empty();
        }
        CompoundTag trim = tag.getCompound("Trim");
        String material = trim.getString("material");
        if (material.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ResourceLocation.parse(material));
    }

    /** Counts how many of the four armor pieces carry each trim material. */
    public static Map<ResourceLocation, Integer> countTrimMaterials(LivingEntity entity) {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            getTrimMaterialId(entity.getItemBySlot(slot)).ifPresent(id -> counts.merge(id, 1, Integer::sum));
        }
        return counts;
    }

    /**
     * Recomputes and applies all trim perks. Call on the server whenever worn armor changes.
     *
     * <p>Only materials whose count changed since the last call are touched. If the config is
     * disabled, all our modifiers are removed and the entity's tracked state is forgotten.
     */
    public static void update(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }

        UUID uuid = entity.getUUID();

        // Perks can be turned off in the config; remove all our modifiers and forget state.
        if (!TrimPerksConfig.isEnabled()) {
            removeAll(entity);
            previousCounts.remove(uuid);
            return;
        }

        Map<ResourceLocation, Integer> currentCounts = countTrimMaterials(entity);
        Map<ResourceLocation, Integer> prevCounts = previousCounts.getOrDefault(uuid, Map.of());

        // 1) Remove modifiers for materials that are no longer present at all.
        for (Map.Entry<ResourceLocation, Integer> entry : prevCounts.entrySet()) {
            if (currentCounts.getOrDefault(entry.getKey(), 0) == 0) {
                removeMaterialModifiers(entity, entry.getKey());
            }
        }

        // 2) Add/update modifiers for current materials, only when the count actually changed.
        for (Map.Entry<ResourceLocation, Integer> entry : currentCounts.entrySet()) {
            ResourceLocation material = entry.getKey();
            int count = entry.getValue();
            if (count == 0) {
                continue;
            }

            int prevCount = prevCounts.getOrDefault(material, 0);
            if (prevCount == count) {
                continue; // Nothing changed for this material.
            }

            PerkTable.MaterialPerks perks = PerkTable.find(material).orElse(null);
            if (perks == null) {
                continue;
            }

            double multiplier = TrimPerksConfig.multiplierFor(perks.name());
            if (multiplier == 0.0) {
                continue;
            }

            // Remove old modifiers for this material, then add the new set.
            removeMaterialModifiers(entity, material);

            // Merge effects with the same key (needed for 3 pieces = hybrid + base).
            Map<String, PerkTable.Effect> merged = new LinkedHashMap<>();
            for (PerkTable.Effect effect : perks.effectsFor(count)) {
                merged.merge(effect.key(), effect, (a, b) ->
                        new PerkTable.Effect(a.key(), a.attribute(), a.amount() + b.amount(), a.operation()));
            }
            for (PerkTable.Effect effect : merged.values()) {
                PerkTable.Effect scaled = new PerkTable.Effect(
                        effect.key(), effect.attribute(), effect.amount() * multiplier, effect.operation());
                add(entity, scaled, PerkTable.modifierId(perks, effect.key()));
            }
        }

        previousCounts.put(uuid, Map.copyOf(currentCounts));
    }

    /** Clears tracked counts for an entity, e.g. when a player leaves or respawns. */
    public static void forget(LivingEntity entity) {
        previousCounts.remove(entity.getUUID());
    }

    /** Removes every modifier this mod could have added for the given material. */
    private static void removeMaterialModifiers(LivingEntity entity, ResourceLocation material) {
        PerkTable.MaterialPerks perks = PerkTable.find(material).orElse(null);
        if (perks == null) {
            return;
        }
        for (PerkTable.Effect effect : perks.allEffects()) {
            remove(entity, effect.attribute(), PerkTable.modifierId(perks, effect.key()));
        }
    }

    /** Removes every modifier this mod could have added before. */
    private static void removeAll(LivingEntity entity) {
        for (PerkTable.MaterialPerks perks : PerkTable.MATERIALS) {
            for (PerkTable.Effect effect : perks.allEffects()) {
                remove(entity, effect.attribute(), PerkTable.modifierId(perks, effect.key()));
            }
        }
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
