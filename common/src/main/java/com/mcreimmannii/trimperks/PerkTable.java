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
 * Resin is included as pure data: the trim material only exists since Minecraft 1.21.4, so on
 * older versions it simply never appears on worn armor. The perk table itself is version-safe
 * because the material is stored as a plain ResourceLocation and resolved from item stacks.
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

            // Bulwark. 4 pieces: armor 3, knockback res. 0.5, explosion kb res. 0.5.
            mat("iron",
                    List.of(add("armor", Attributes.ARMOR, 0.25),
                            add("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.05)),
                    List.of(add("armor", Attributes.ARMOR, 0.5),
                            add("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.1)),
                    List.of(add("armor", Attributes.ARMOR, 1.5),
                            add("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.2),
                            add("explosion_knockback_resistance", Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 0.5))),

            // Juggernaut. 4 pieces: toughness 4, armor 4.
            mat("diamond",
                    List.of(add("armor_toughness", Attributes.ARMOR_TOUGHNESS, 0.25),
                            add("armor", Attributes.ARMOR, 0.25)),
                    List.of(add("armor_toughness", Attributes.ARMOR_TOUGHNESS, 1.0),
                            add("armor", Attributes.ARMOR, 1.0)),
                    List.of(add("armor_toughness", Attributes.ARMOR_TOUGHNESS, 2.0),
                            add("armor", Attributes.ARMOR, 2.0))),

            // Hellforged. 4 pieces: burning -50%, armor 6, explosion kb res. 0.6, fall damage -25%.
            mat("netherite",
                    List.of(pct("burning_time", Attributes.BURNING_TIME, -0.02),
                            add("armor", Attributes.ARMOR, 0.25)),
                    List.of(pct("burning_time", Attributes.BURNING_TIME, -0.12),
                            add("armor", Attributes.ARMOR, 1.0),
                            add("explosion_knockback_resistance", Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 0.2)),
                    List.of(pct("burning_time", Attributes.BURNING_TIME, -0.30),
                            add("armor", Attributes.ARMOR, 4.0),
                            add("explosion_knockback_resistance", Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 0.4),
                            pct("fall_damage", Attributes.FALL_DAMAGE_MULTIPLIER, -0.25))),

            // Executioner. 4 pieces: damage +20%, entity reach 0.5.
            mat("quartz",
                    List.of(pct("attack_damage", Attributes.ATTACK_DAMAGE, 0.01)),
                    List.of(pct("attack_damage", Attributes.ATTACK_DAMAGE, 0.04),
                            add("entity_reach", Attributes.ENTITY_INTERACTION_RANGE, 0.2)),
                    List.of(pct("attack_damage", Attributes.ATTACK_DAMAGE, 0.12),
                            add("entity_reach", Attributes.ENTITY_INTERACTION_RANGE, 0.3))),

            // Overclock. 4 pieces: attack speed +20%, mining speed +40%.
            mat("redstone",
                    List.of(pct("attack_speed", Attributes.ATTACK_SPEED, 0.01),
                            pct("block_break_speed", Attributes.BLOCK_BREAK_SPEED, 0.02)),
                    List.of(pct("attack_speed", Attributes.ATTACK_SPEED, 0.04),
                            pct("block_break_speed", Attributes.BLOCK_BREAK_SPEED, 0.08)),
                    List.of(pct("attack_speed", Attributes.ATTACK_SPEED, 0.12),
                            pct("block_break_speed", Attributes.BLOCK_BREAK_SPEED, 0.24))),

            // Architect. 4 pieces: block reach 1, step height 0.5, safe fall distance +50%.
            mat("copper",
                    List.of(add("block_reach", Attributes.BLOCK_INTERACTION_RANGE, 0.1)),
                    List.of(add("block_reach", Attributes.BLOCK_INTERACTION_RANGE, 0.2),
                            add("step_height", Attributes.STEP_HEIGHT, 0.4)),
                    List.of(add("block_reach", Attributes.BLOCK_INTERACTION_RANGE, 0.4),
                            add("step_height", Attributes.STEP_HEIGHT, 0.1),
                            pct("safe_fall_distance", Attributes.SAFE_FALL_DISTANCE, 0.5))),

            // Pathfinder. 4 pieces: move speed +20%, jump strength +20%.
            mat("emerald",
                    List.of(pct("movement_speed", Attributes.MOVEMENT_SPEED, 0.01)),
                    List.of(pct("movement_speed", Attributes.MOVEMENT_SPEED, 0.04),
                            pct("jump_strength", Attributes.JUMP_STRENGTH, 0.05)),
                    List.of(pct("movement_speed", Attributes.MOVEMENT_SPEED, 0.12),
                            pct("jump_strength", Attributes.JUMP_STRENGTH, 0.15))),

            // Phantom. 4 pieces: sneak speed +220%, movement efficiency 0.5.
            mat("amethyst",
                    List.of(pct("sneaking_speed", Attributes.SNEAKING_SPEED, 0.05)),
                    List.of(pct("sneaking_speed", Attributes.SNEAKING_SPEED, 0.20),
                            add("movement_efficiency", Attributes.MOVEMENT_EFFICIENCY, 0.2)),
                    List.of(pct("sneaking_speed", Attributes.SNEAKING_SPEED, 1.80),
                            add("movement_efficiency", Attributes.MOVEMENT_EFFICIENCY, 0.3))),

            // Abyssal. 4 pieces: oxygen 2, water movement 0.5, underwater mining +400% (base 0.2 -> about surface speed).
            mat("lapis",
                    List.of(add("oxygen_bonus", Attributes.OXYGEN_BONUS, 0.25)),
                    List.of(add("oxygen_bonus", Attributes.OXYGEN_BONUS, 0.5),
                            add("water_movement_efficiency", Attributes.WATER_MOVEMENT_EFFICIENCY, 0.1)),
                    List.of(add("oxygen_bonus", Attributes.OXYGEN_BONUS, 0.5),
                            add("water_movement_efficiency", Attributes.WATER_MOVEMENT_EFFICIENCY, 0.4),
                            pct("submerged_mining_speed", Attributes.SUBMERGED_MINING_SPEED, 4.0))),

            // Prospector. 4 pieces: luck 3.
            mat("gold",
                    List.of(add("luck", Attributes.LUCK, 0.25)),
                    List.of(add("luck", Attributes.LUCK, 0.5)),
                    List.of(add("luck", Attributes.LUCK, 1.5))),

            // Adhesive. 4 pieces: movement efficiency +0.9, safe fall +50%, step height 0.3.
            // Resin trim only exists since 1.21.4; on older versions this entry is simply unused.
            mat("resin",
                    List.of(add("movement_efficiency", Attributes.MOVEMENT_EFFICIENCY, 0.05)),
                    List.of(add("movement_efficiency", Attributes.MOVEMENT_EFFICIENCY, 0.20),
                            add("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE, 0.10)),
                    List.of(add("movement_efficiency", Attributes.MOVEMENT_EFFICIENCY, 0.50),
                            add("safe_fall_distance", Attributes.SAFE_FALL_DISTANCE, 0.5),
                            add("step_height", Attributes.STEP_HEIGHT, 0.3)))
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
