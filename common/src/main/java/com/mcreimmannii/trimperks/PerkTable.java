package com.mcreimmannii.trimperks;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hardcoded perk table (vanilla attributes only, so it works on every loader). No debuffs.
 * Source of truth: trimperks_perks.xlsx. Keep both in sync when changing values.
 *
 * Every material has three layers, all ADDITIVE:
 *   perPiece : multiplied by the number of matching pieces (1 to 4)
 *   bonus2   : added once when 2 or more pieces match
 *   bonus4   : added once when 4 pieces match (on top of bonus2)
 * total(n) = perPiece * n  +  (n >= 2 ? bonus2 : 0)  +  (n >= 4 ? bonus4 : 0)
 *
 * The per piece values are small on purpose; the set bonuses carry most of the power
 * (2 pieces allow hybrids, 4 pieces reward full commitment).
 *
 * Percent values use ADD_MULTIPLIED_BASE and are written as fractions (0.12 = +12%).
 * An effect that only exists at 4 pieces has no entry in perPiece and bonus2.
 *
 * Ported to Minecraft 1.20.1: only attributes available in 1.20.1 are used.
 * Materials whose perk effects require attributes added after 1.20.1
 * (e.g. BLOCK_INTERACTION_RANGE, SNEAKING_SPEED, MOVEMENT_EFFICIENCY, ...)
 * are simply inert on this version — the material entry exists but no modifier
 * will ever be applied, matching how resin is already handled.
 */
public final class PerkTable {

    /** key must be unique per material; it is used to build the modifier id. */
    public record Effect(String key, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
    }

    public record MaterialPerks(String name, ResourceLocation material,
                                List<Effect> perPiece, List<Effect> bonus2, List<Effect> bonus4) {

        /** All effects of the material, used to remove every modifier this mod could have added. */
        public List<Effect> allEffects() {
            List<Effect> all = new ArrayList<>(perPiece);
            all.addAll(bonus2);
            all.addAll(bonus4);
            return all;
        }

        /** The effects for a number of matching pieces (0 to 4), already summed per effect key. */
        public List<Effect> effectsFor(int pieces) {
            if (pieces <= 0) {
                return List.of();
            }
            int n = Math.min(pieces, 4);

            Map<String, Effect> merged = new LinkedHashMap<>();
            for (Effect effect : perPiece) {
                merge(merged, effect, effect.amount() * n);
            }
            if (n >= 2) {
                for (Effect effect : bonus2) {
                    merge(merged, effect, effect.amount());
                }
            }
            if (n >= 4) {
                for (Effect effect : bonus4) {
                    merge(merged, effect, effect.amount());
                }
            }
            return new ArrayList<>(merged.values());
        }

        private static void merge(Map<String, Effect> merged, Effect effect, double amount) {
            merged.merge(effect.key(),
                    new Effect(effect.key(), effect.attribute(), amount, effect.operation()),
                    (a, b) -> new Effect(a.key(), a.attribute(), a.amount() + b.amount(), a.operation()));
        }
    }

    private static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE;
    private static final AttributeModifier.Operation PCT = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

    public static final List<MaterialPerks> MATERIALS = List.of(

            // Bulwark. 4 pieces: armor 3, knockback res. 0.5.
            mat("iron",
                    List.of(add("armor", Attributes.ARMOR, 0.25),
                            add("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.05)),
                    List.of(add("armor", Attributes.ARMOR, 0.5),
                            add("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.1)),
                    List.of(add("armor", Attributes.ARMOR, 1.5),
                            add("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.2))),

            // Juggernaut. 4 pieces: toughness 4, armor 4.
            mat("diamond",
                    List.of(add("armor_toughness", Attributes.ARMOR_TOUGHNESS, 0.25),
                            add("armor", Attributes.ARMOR, 0.25)),
                    List.of(add("armor_toughness", Attributes.ARMOR_TOUGHNESS, 1.0),
                            add("armor", Attributes.ARMOR, 1.0)),
                    List.of(add("armor_toughness", Attributes.ARMOR_TOUGHNESS, 2.0),
                            add("armor", Attributes.ARMOR, 2.0))),

            // Executioner. 4 pieces: damage +20% (entity_reach not available in 1.20.1).
            mat("quartz",
                    List.of(pct("attack_damage", Attributes.ATTACK_DAMAGE, 0.01)),
                    List.of(pct("attack_damage", Attributes.ATTACK_DAMAGE, 0.04)),
                    List.of(pct("attack_damage", Attributes.ATTACK_DAMAGE, 0.12))),

            // Overclock. 4 pieces: attack speed +20% (block_break_speed not available in 1.20.1).
            mat("redstone",
                    List.of(pct("attack_speed", Attributes.ATTACK_SPEED, 0.01)),
                    List.of(pct("attack_speed", Attributes.ATTACK_SPEED, 0.04)),
                    List.of(pct("attack_speed", Attributes.ATTACK_SPEED, 0.12))),

            // Architect. 4 pieces: armor 2 (block_reach, step_height, safe_fall not available in 1.20.1).
            mat("copper",
                    List.of(add("armor", Attributes.ARMOR, 0.1)),
                    List.of(add("armor", Attributes.ARMOR, 0.2)),
                    List.of(add("armor", Attributes.ARMOR, 0.4))),

            // Pathfinder. 4 pieces: move speed +20%, jump strength +20%.
            mat("emerald",
                    List.of(pct("movement_speed", Attributes.MOVEMENT_SPEED, 0.01)),
                    List.of(pct("movement_speed", Attributes.MOVEMENT_SPEED, 0.04),
                            pct("jump_strength", Attributes.JUMP_STRENGTH, 0.05)),
                    List.of(pct("movement_speed", Attributes.MOVEMENT_SPEED, 0.12),
                            pct("jump_strength", Attributes.JUMP_STRENGTH, 0.15))),

            // Prospector. 4 pieces: luck 3.
            mat("gold",
                    List.of(add("luck", Attributes.LUCK, 0.25)),
                    List.of(add("luck", Attributes.LUCK, 0.5)),
                    List.of(add("luck", Attributes.LUCK, 1.5))),

            // Netherite. 4 pieces: armor 4 (burning_time, explosion_kb_resistance, fall_damage_multiplier not available in 1.20.1).
            mat("netherite",
                    List.of(add("armor", Attributes.ARMOR, 0.25)),
                    List.of(add("armor", Attributes.ARMOR, 1.0)),
                    List.of(add("armor", Attributes.ARMOR, 4.0))),

            // Amethyst. Inert on 1.20.1 (sneaking_speed, movement_efficiency not available).
            mat("amethyst",
                    List.of(),
                    List.of(),
                    List.of()),

            // Lapis. Inert on 1.20.1 (oxygen_bonus, water_movement_efficiency, submerged_mining_speed not available).
            mat("lapis",
                    List.of(),
                    List.of(),
                    List.of()),

            // Resin. Inert on 1.20.1 (movement_efficiency, safe_fall_distance, step_height not available).
            mat("resin",
                    List.of(),
                    List.of(),
                    List.of()))
    );

    private PerkTable() {
    }

    /** Finds the perks of a trim material by its id, e.g. minecraft:diamond. */
    public static java.util.Optional<MaterialPerks> find(ResourceLocation material) {
        for (MaterialPerks perks : MATERIALS) {
            if (perks.material().equals(material)) {
                return java.util.Optional.of(perks);
            }
        }
        return java.util.Optional.empty();
    }

    /** Finds the perks of a trim material by its short name, e.g. "diamond". */
    public static java.util.Optional<MaterialPerks> findByName(String name) {
        for (MaterialPerks perks : MATERIALS) {
            if (perks.name().equals(name)) {
                return java.util.Optional.of(perks);
            }
        }
        return java.util.Optional.empty();
    }

    /** Deterministic modifier id, so exactly our own modifier can be removed again. */
    public static ResourceLocation modifierId(MaterialPerks perks, String key) {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, perks.name() + "/" + key);
    }

    private static MaterialPerks mat(String name, List<Effect> perPiece, List<Effect> bonus2, List<Effect> bonus4) {
        return new MaterialPerks(name, ResourceLocation.withDefaultNamespace(name), perPiece, bonus2, bonus4);
    }

    private static Effect add(String key, Holder<Attribute> attribute, double amount) {
        return new Effect(key, attribute, amount, ADD);
    }

    private static Effect pct(String key, Holder<Attribute> attribute, double amount) {
        return new Effect(key, attribute, amount, PCT);
    }
}
