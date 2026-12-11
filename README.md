# Sovereign Override (主权覆写)

> **Digital Divinity counter-horror mod for Minecraft 1.20.1 (Fabric & Forge).**  
> Built for turning the tables on relentless horror modpacks—combining **Bullet-Time Spatial Quickhacking**, **High-Speed Cyber-Melee Executions**, a **Smart Obstacle-Weaving Orbital Lance ("Wrath of Heaven")**, and a **5-layer Anti-Countermeasure Defense Architecture**.

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green.svg)]()
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20Forge-orange.svg)]()

---

## Core Design Pillars

- **Zero 2D ClickGUI Clutter**: Native 3D **Bullet-Time Spatial Quickhack & Live Reality Rewrite**—freeze hostile entities to `0.05x`, inspect hidden immunities, and queue combo protocols straight in world space.
- **High-Speed Cyber-Melee Executioner**: ShadowStep Blink, Phase-Walk through cave/Backrooms walls, crisp geometric melee combos with Hitstop, Code Parry, and point-blank wireframe disintegration executions.
- **Smart Orbital Weapon (`SMART_ORBITAL_LANCE`)**: Guided energy beam that weaves cleanly around obstacles/bases, splits into multiple surgical lances at the terminal zone, and escalates into **"Wrath of Heaven"** readable-speed geometric breaching when targets hide behind sealed barriers.
- **Extreme Anti-Countermeasure as Gameplay Juice**: Stealth survival sovereignty (`isCreative()` remains `false`), high-priority Mixins against direct `setHealth(0)` / `SynchedEntityData` kills / `discard()` / fake bans, caller-level `ServerLevel.tickNonPassenger` AI hijack, hard entity-storage erasure bypassing overridden `remove()`/`discard()`, anti-resurrection quarantine, and `StackWalker`-traced `[DENIED]` intercept feedback.
- **First-Class Compatibility**: Designed from day one for **Sodium / Embeddium**, **Iris / Oculus**, **Veil** (*Backrooms: Found Footage*), **EntityCulling**, **ImmediatelyFast**, **EnhancedVisuals**, and **Hardcore Revival**.
- **Singleplayer & LAN/Co-op Ready**: Server-authoritative permission config with configurable player whitelist and feature whitelist (defaults to all OP players + all features).

## First-Batch Target Modpacks (MC 1.20.1)

| Modpack | Loader | Focus Areas |
| :--- | :--- | :--- |
| **Backrooms: Found Footage** | Fabric 1.20.1 | Veil shader compatibility, VHS/darkness bypass, Phase-Walk & corridor-weaving Orbital Lance |
| **Cave Horror Project 1** | Forge 1.20.1 | Cave Dweller / ArPhEx / Weeping Angels privilege stripping, Oculus + Embeddium compatibility |
| **Zombie Invade 100 Days** | Forge 1.20.1 | Lost Cities skyline-weaving multi-beam horde purge, EnhancedVisuals & Hardcore Revival synergy |

## Project Structure

- `common/` — Shared Mojang-mapped game logic, security kernel, Mixins, networking protocol, and localization (`en_us` / `zh_cn`).
- `fabric/` — Fabric 1.20.1 entrypoint, Fabric API networking/rendering hooks, and Fabric-specific compatibility.
- `forge/` — Forge 1.20.1 entrypoint, Forge networking/rendering hooks, and ModLauncher integration.

## Building from Source

Requires **JDK 17**:

```bash
./gradlew build
```

Artifacts are output to:
- `fabric/build/libs/`
- `forge/build/libs/`

## License

Licensed under the [Apache License 2.0](LICENSE).
