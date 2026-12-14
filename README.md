# Sovereign Override (主权覆写)

> **Digital Divinity counter-horror multi-loader mod for Minecraft 1.20.1 (Fabric & Forge).**  
> Turn the tables on unfair horror modpacks without breaking survival immersion or ruining your world—featuring **Bullet-Time Spatial Quickhacking**, **Sandevistan High-Speed Cyber-Melee Executions**, a **Smart Obstacle-Weaving Orbital Lance ("Wrath of Heaven")**, **Jumpscare/Death-Screen Shattering**, **Procedural OpenAL Sci-Fi Audio + Custom BGM**, and a **5-layer Anti-Countermeasure Defense Architecture**.

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green.svg)]()
[![Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20Forge-orange.svg)]()

---

## Key Features

### 1. Zero 2D ClickGUI — Diegetic Bullet-Time Spatial Quickhack
- Hold **`Left Alt`** to drop nearby hostile mobs and projectiles into **`0.05x` Bullet-Time** (LAN/Co-op safe: never freezes teammates!).
- **Look at any entity**: A razor-clean 3D-projected Reality Inspector card locks onto it via a leader line, exposing its Mod ID, HP, and Invulnerability status. Scroll to select and **Left-Click to queue up to 4 combo protocols** (`DEPRIVILEGE` → `AI::FREEZE / PANIC_FLEE / INFIGHT` → `GRAV::SLAM` → `ORBITAL::LANCE` / `WRATH::HEAVEN` / `EXEC::PURGE`), Right-Click to undo, and **release `Left Alt`** to watch the combo detonate sequentially!
- **Look at open sky/air**: Instantly toggle **Reality Scan (`TRUE_SIGHT`)**, **Phase-Walk (noclip through caves/Backrooms walls)**, **Sandevistan Combat (`0.2x`)**, **Stealth Sovereign Flight**, **Reality Snapshot Rollback**, or **Trace & Smite Recent Hostile**.

### 2. High-Speed Cyber-Melee Executioner & Dual-Track Last-Stand
- **Dual-Track Trigger**: Play survival horror normally while passive Layer 0 shields block fake-bans/crashes. Press **`R`** anytime to Ascend—or if you take a **lethal blow** (or drop into **Hardcore Revival** downed state), time freezes for 3 seconds: press **`R`** to **shatter the death screen**, blast nearby monsters away, and burst straight into Ascended mode!
- **Left-Click Vector Slash Combos**: 3-hit geometric plasma-blade cleave with Hitstop micro-freeze, unstoppable damage, and **Wall-Slam** rubble shockwaves (no accidental house griefing).
- **`X` ShadowStep Blink**: Instantly blink behind a locked monster's back (up to 32 blocks) or dash 14 blocks forward with concentric geometric phase rings.
- **`C` Code Parry / Point-Blank Execution**: Tap while targeting a mob to flash point-blank and collapse it into rising wireframe voxels + anti-resurrection Quarantine; tap in open combat to unleash a metallic **Code Parry Shockwave** reflecting projectiles and stripping nearby invulnerabilities.

### 3. Smart Orbital Weapon (`ORBITAL_LANCE` & `WRATH_OF_HEAVEN`)
- **Obstacle-Weaving 3D Routing**: Launches at an exhilarating, trackable speed (`~28–31 blocks/sec`), bending around cave roofs, Backrooms corridors, and Lost Cities skyscrapers while leaving glowing geometric refraction rings at every turn.
- **Terminal MIRV Multi-Beam Split**: Blooms a rotating Prism Halo above the target zone and splits into **3–12 surgical lances** striking all nearby threats simultaneously.
- **Wrath of Heaven (Conditional Breaching)**: If a monster hides inside a completely sealed bunker/wall (or you authorize `WRATH::HEAVEN`), the beam shifts to blazing crimson-gold, carving a readable-speed geometric bore straight through barriers while protecting player container blocks (`BlockEntity`) and automatically recording every block into **Reality Rollback**!

### 4. Five-Layer Anti-Countermeasure Defense (Every Block = Gameplay Juice)
- **Layer 0 · Kernel Guard**: Blocks external meta-horror mods calling `Minecraft.stop()`, `delayCrash()`, `MinecraftServer.halt()`, or hijacking `Window.setTitle()`.
- **Layer 1 · Stealth Sovereignty**: Keeps `player.isCreative() == false` to evade anti-creative checks; high-priority Mixins block `hurt()`, `setHealth(0)`, direct `SynchedEntityData` health tampering, `die()`, `kill()`, `remove(KILLED/DISCARDED)`, `Inventory.clearContent()`, forced `setGameMode()`, and malicious singleplayer `disconnect()` fake-bans. Every blocked attempt is traced via Java 17 `StackWalker` into crisp `[INTERCEPTED]` / `[KERNEL_LOCK]` HUD alerts and Override Charge.
- **Layer 2 · Unstoppable Erasure & Quarantine**: Bypasses subclass-overridden `hurt()`, `setHealth()`, `remove()`, `discard()`, and Forge's `onRemovedFromWorld()`; hijacks AI at `ServerLevel.tickNonPassenger` and suppresses static-hook respawns at `ServerLevel.addFreshEntity`.
- **Layer 3 · Sensory & Audio Takeover**: Silences horror screams while Ascended, strips forced cave/Backrooms darkness fog and horror `PostChain` shaders (without touching Iris/Oculus!), soft-clears `EnhancedVisuals` blood overlays, blocks hostile camera locks, and slices/shatters fullscreen jumpscare overlays into tumbling glass shards (`[JUMPSCARE // DENIED]`).
- **Built-In Procedural 44.1kHz Stereo SFX + Custom BGM**: Ships with 12 synthesized sci-fi/divine OpenAL SFX and automatically streams any `.ogg` tracks you drop into `config/sovereign_override/bgm/` upon Ascending!

---

## Controls (Default Keybinds)

| Key | Action |
| :--- | :--- |
| **`R`** | Protocol: Ascend (Toggle) / **Shatter Death during Last-Stand** |
| **Hold `Left Alt`** | **Bullet-Time Spatial Quickhack** (`Scroll` Select · `LMB` Queue/Activate · `RMB` Undo · `Release` Detonate) |
| **`LMB` (Ascended)** | 3-Hit High-Speed Vector Slash Combo (preserves normal block mining) |
| **`X`** | ShadowStep Blink / Instant Backstab |
| **`C`** | Point-Blank Execution (on target) / Code Parry Shockwave |
| **`G`** / **`V`** | Quick Deprivilege / Quick Conceptual Purge |

## Commands (`/sovereign ...`)

- `/sovereign ascend` — Toggle Stealth Sovereignty
- `/sovereign dummy` — Summon built-in **Apex Horror Dummy** (simulates `/kill` immunity, `hurt()->false`, `setHealth(0)`, forced survival, inventory wipe, fake-ban disconnect, and respawn cloning!)
- `/sovereign orbital [wrath]` — Fire Smart Orbital Lance (or force Wrath of Heaven) at crosshair target
- `/sovereign execute` / `/sovereign strip` / `/sovereign strike` / `/sovereign purge [seconds]`
- `/sovereign hijack <freeze|flee|infight|suspend|release>`
- `/sovereign rollback` — Restore blocks from latest Reality Snapshot
- `/sovereign quarantine <list|clear>` — Inspect or clear anti-respawn Quarantine
- `/sovereign theme <cyan|gold|blackwall>` — Switch color presets live
- `/sovereign testshatter` — Preview the Jumpscare/Death Shatter animation
- `/sovereign status` / `/sovereign reload`

## Configuration (`config/sovereign_override/`)

- **`server_policy.json`**: Server-authoritative player whitelist, OP requirement, per-feature whitelist (`enabledFeatures`), container protection toggle, default Quarantine duration, and hostile/friendly mod namespace lists.
- **`client_theme.json`**: Color preset (`DUAL_CYAN_CRIMSON`, `DUAL_GOLD_CRIMSON`, `BLACKWALL_CRIMSON`), horror sound muting, custom BGM toggle, telemetry toast toggle.
- **`bgm/`**: Drop any `.ogg` Vorbis music tracks here to play automatically during Ascended mode!

## First-Batch Verified Modpack Compatibility (MC 1.20.1)

| Modpack | Loader | Built-In Synergy |
| :--- | :--- | :--- |
| **Backrooms: Found Footage** | Fabric 1.20.1 | Native `spb-revamped` (`SkinWalker`/`Smiler`/`Walker`) & `horrormessages` threat awareness, Veil & `RenderScale` safe zero-FBO rendering, `EnhancedVisuals` blood-clearing, `BetterThirdPerson` safe camera guard |
| **Cave Horror Project 1** | Forge 1.20.1 | Cave Dweller / ArPhEx / Weeping Angels privilege stripping, Embeddium + Oculus + EntityCulling safe rendering, cave-weaving Orbital Lance |
| **Zombie Invade 100 Days** | Forge 1.20.1 | **Hardcore Revival** downed-state Last-Stand rescue, `EnhancedVisuals` overlay purge, Lost Cities skyline-weaving multi-beam horde splitter |

## Building from Source

Requires **JDK 17** (for compilation) and **JDK 21** (for NeoFormRuntime artifact generation):

```bash
./gradlew build
```

Artifacts are output to:
- `fabric/build/libs/sovereign_override-fabric-1.20.1-1.0.0.jar`
- `forge/build/libs/sovereign_override-forge-1.20.1-1.0.0.jar`

## License

Licensed under the [Apache License 2.0](LICENSE).
