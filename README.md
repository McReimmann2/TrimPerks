# Trim Perks

A Minecraft 1.21.1 mod that makes **armor trims grant attribute perks**, scaling with how many pieces share the same trim material.

Wear matching trimmed armor to gain bonuses. Two pieces unlock hybrid perks, four pieces reward full commitment. No debuffs — buffs only.

## Supported loaders

- **Fabric** (Fabric API 0.109.0+)
- **Forge** (52.0.28)
- **NeoForge** (21.1.80)

Minecraft version range: `[1.21.1, 1.22)`  
Java: 21+

## How it works

Each trim material has a themed role and three additive layers:

| Material | Role | 4-piece highlight |
|----------|------|-------------------|
| Iron | Bulwark | Armor +3, Knockback Resistance +0.5 |
| Diamond | Juggernaut | Toughness +4, Armor +4 |
| Netherite | Hellforged | Armor +6, Burning Time −50%, Fall Damage −25% |
| Quartz | Executioner | Attack Damage +20%, Entity Reach +0.5 |
| Redstone | Overclock | Attack Speed +20%, Mining Speed +40% |
| Copper | Architect | Block Reach +1, Step Height +0.5 |
| Emerald | Pathfinder | Move Speed +20%, Jump Strength +20% |
| Amethyst | Phantom | Sneak Speed +220%, Movement Efficiency |
| Lapis | Abyssal | Oxygen +2, Water Movement +0.5, Underwater Mining +400% |
| Gold | Prospector | Luck +3 |
| Resin | Adhesive | Movement Efficiency +0.9, Safe Fall +50%, Step Height +0.3 |

Resin trim only exists in Minecraft 1.21.4+. On 1.21.1–1.21.3 the resin entry is present but never triggers, so the mod works on every version in its range.

The final value for each effect is:

```
base amount × number of matching pieces × global multiplier × material multiplier
```

## Config

A shared JSON config is created at `config/trimperks.json` on first launch:

```json
{
  "enabled": true,
  "globalMultiplier": 1.0,
  "materialMultipliers": {
    "iron": 1.0,
    "copper": 1.0,
    "gold": 1.0,
    "lapis": 1.0,
    "emerald": 1.0,
    "diamond": 1.0,
    "netherite": 1.0,
    "redstone": 1.0,
    "amethyst": 1.0,
    "quartz": 1.0,
    "resin": 1.0
  }
}
```

- `enabled: false` disables all trim perks without uninstalling.
- `globalMultiplier` scales every perk from every material.
- `materialMultipliers` scales per-material (keyed by the short name, e.g. `"iron"` or `"resin"`).
- Missing keys are filled in automatically and the file is rewritten on startup.
- Changes take effect after a restart.

## Tooltips

Hover over trimmed armor to see a perk header. Hold **Shift** for the full perk list. Hover over trim material items (iron ingot, diamond, etc.) while the smithing table screen is open to see that material's perk list.

## Building

```bash
./gradlew build
```

Outputs are in `build/libs/` for each loader module (`fabric`, `forge`, `neoforge`).

## License

MIT
