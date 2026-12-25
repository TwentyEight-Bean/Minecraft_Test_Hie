# Yonko Devil Fruits — Complete AI Handover & Architecture Reference (v7.4.0 Final)

- **Target:** Minecraft Java Edition `1.20.1` · Forge `47.3+` · Java `17` · **Zero hard mod dependencies**
- **Mod ID:** `yonkofruits` · **Entry Point:** `com.magufruit.MaguFruitMod`
- **Soft-Compat:** `EpicFightCompat` (reflection-only for Epic Fight `20.14.17+`, zero hard imports).

---

## 1. Shared Core & Client Architecture

| System | Key Files | Responsibility |
| :--- | :--- | :--- |
| **Core Energy & Combat** | `com.yonkofruits.core.YonkoCombatCore`, `IYonkoCoreData`, `YonkoCoreData`, `SyncYonkoCoreS2C` | Shared Mana `0–1000` (costs: `Z=120, X=180, C=220, G=280, V=300, R=380, F=100`, Gura Ult `520`, Pika Step `35`), `1.25s` GCD, `SKILL_DAMAGE_DEPTH` recursion guard, bare-hand / summoned-weapon melee passive rules. |
| **Network Bus** | `com.magufruit.network.MaguNetwork`, `QuickFruitActionC2S`, `MaguDamageNumberS2C`, `UpdateMaguConfigC2S` | Single Forge `SimpleChannel` carrying all 19 C2S/S2C packets across all 4 fruits + config GUI (`[K]`). |
| **Input & World VFX** | `com.magufruit.client.MaguClientEvents`, `MaguClientRegistry`, `MaguClientVfxState` | `[TAB]` Combat Mode (`1–7` for Magu/Gura/Hie, `1–8` for Pika), `[R]` Cast/Hold-Release, `[H]` Summon/Stash Weapon, `[B]` Pika Tenrai, `[Mouse 4]` Pika Target Lock, `[K]` Config Panel, `RenderHandEvent` (1st-person Pika `[Z]` aim), `RenderLevelStageEvent` (all world VFX). |
| **HUD Overlays** | `YonkoModernHudOverlay`, `YonkoCastBarOverlay` | Liquid Glass vertical skill dock, Ultimate gauge bar, Mana bar above hunger, Pika `STEP/MARK` chip, 2-track Cast/Duration HUD (including HUD-2 5-pip stage meter for Pika `[Z]` & Gura `[Z]`). |
| **Character Animations** | `com.magufruit.mixin.client.HumanoidModelMixin`, `YonkoPosePresets`, `EpicFightCompat` | Vanilla 3rd-person limb poses + `PlayerModel` sleeve/jacket/pants sync; Epic Fight Battle Mode animation dispatch via reflection. |
| **Terrain & Temp Blocks** | `VolcanicTerrainDestroyer`, `TectonicTerrainDestroyer`, `GlacialTerrainFreezer`, `TemporaryBlockManager`, `TemporaryIceManager` | Config-gated (`[K] Destruction`) crater carving, flying terrain debris (`MaguFakeDebrisEntity`, `HieIceDebrisEntity`), temporary ice/magma cleanup. |

---

## 2. Devil Fruit Modules (All 4 Fruits)

### A. Magu Magu no Mi (Admiral Akainu) — `com.magufruit.*`
- **Capability / Packets / Core:** `IMaguData`, `MaguData`, `SyncMaguDataS2C`, `MaguInputC2S`, `MaguEffectS2C`, `MaguSkillManager`, `MaguCombatEvents`, `MaguProceduralMeshes`.
- **Resource:** `Core Heat (0–100%)` (unlocks `[R]` Punk Hazard; cools after `8s` idle outside own domain).
- **Skills:**
  - `[M1]` 3-hit magma punch combo.
  - `[Z]` *Dai Funka* (Tap/Hold magma fist projectile).
  - `[X]` *Volcanic Eruption* (stomp + upward magma pillars, `vy=1.48`).
  - `[C]` *Inugami Guren* (Tap swipe / Hold lunge-drag-bite + Conqueror's Haki).
  - `[G]` *Meigo* (high-speed armor-piercing magma claw dash).
  - `[V]` *Ryusei Kazan* (meteor fist barrage).
  - `[R]` *Punk Hazard* (requires `100% Core Heat`; ascends `+13.5b`, slams domain `23b` for `12s`; Recast pulls & detonates).
  - `[F]` *Magma Surge* (low-altitude molten flight + magma puddles).

### B. Gura Gura no Mi (Whitebeard) — `com.gurafruit.*`
- **Capability / Packets / Core:** `IGuraData`, `GuraData`, `SyncGuraDataS2C`, `GuraInputC2S`, `GuraEffectS2C`, `GuraSkillManager`, `RiftScarRegistry`, `GuraCombatEvents`, `GuraProceduralMeshes`.
- **Weapon `[H]`:** *Murakumogiri* (`MurakumogiriItem`, hotbar swap preservation).
- **Resources (v7.3.8 balanced):** `Seismic Resonance (0–100%)` (gained on real hit via `applyGuraDamage`, decays after `8s` idle) + persistent black **Rift Scars** (`RiftScarRegistry`: created when `SpatialFractureEntity` expires, lasts `30s`, max `10` scars).
- **Skills:**
  - `[M1]` 3-hit heavy quake / Murakumogiri combo.
  - `[Z]` *Kaishin* — **5-Stage Overcharge (`LV 1 → MAX`, HUD-2 5-pip)** scaling fan shockwave range `~17.5b → ~61b`, width `14 → 32b`, damage `14.5 → 34.0`.
  - `[X]` *Resonance Rupture* — Stomp that carves faultline + detonates & restores all active anchors & black Rift Scars in `36b`.
  - `[C]` *Spatial Clamp* — 3-beat inward spatial grab + shatter.
  - `[G]` *Heaven Splitter* — Heavy directional tectonic cleave.
  - `[V]` *Twin Tsunamis* — Flanking water walls converging into central collision.
  - `[R]` *Shima Yurashi* — Requires **`100% Seismic Resonance` + `6–10` Rift Scars/Anchors in `48b` + `520 MP`**; ascends `+22b`, detonates all scars (`12 → 24` bonus dmg/scar), slams meteor crater.
  - `[F]` *Sovereign's Leap* — Stomp → high leap (`vy=1.72`) → hover aim → Earthsplitter Dive.

### C. Hie Hie no Mi (Admiral Aokiji) — `com.hiefruit.*`
- **Capability / Packets / Core:** `IHieData`, `HieData`, `SyncHieDataS2C`, `HieInputC2S`, `HieEffectS2C`, `HieSkillManager`, `HieCombatEvents`, `HieProceduralMeshes`.
- **Weapon `[H]`:** *Ice Saber* (`IceSaberItem`, safe NBT stash/restore).
- **Resource:** `Absolute Zero (0–100%)` (unlocks `[R]` ICE AGE).
- **Skills:**
  - `[M1]` 3-hit frost / Ice Saber combo.
  - `[Z]` *Ice Partisan* (Tap/Hold ice spear volley).
  - `[X]` *Pheasant Beak* (giant frost bird wave).
  - `[C]` *Ice Time Capsule* (stomp freezing prison & frost wave).
  - `[G]` *Ice Glove* (frost dash & shatter punch).
  - `[V]` *Glacial Meteor* (chargeable aerial ice meteor, Quick/Full leap `1.35 / 1.65`).
  - `[R]` *ICE AGE* (requires `100% Absolute Zero`; ascends `+11.5b`, freezes `36b` domain for `12s`; Recast drops giant ice drill + crater).
  - `[F]` *Glacial Glide* (ice skate + frost walker + Spacebar ice ramp jump).

### D. Pika Pika no Mi (Admiral Kizaru) — `com.pikafruit.*` (v7.4.0 Complete)
- **Capability / Packets / Core:** `IPikaData`, `PikaData`, `SyncPikaDataS2C`, `PikaInputC2S`, `PikaEffectS2C`, `PikaSkillManager`, `PikaLightMarkManager`, `PikaCombatEvents`, `PikaProceduralMeshes`.
- **Weapon `[H]`:** *Ama no Murakumo* (`AmaNoMurakumoItem`, safe NBT stash/restore + RMB *Thiên Quang Kiếm Trảm*).
- **Resources:** `Solar Radiance (0–100%)` (unlocks `[B]` TENRAI), `Light-Step Stacks (0–5)` (`3.5s`/stack), `Light Marks (0–3)` (unlimited distance in same loaded dimension; applied by `[Z]`, `[X]`, `[G]`, `[R]`, `[Mouse 4]`).
- **Skills (8 Slots):**
  1. **`[Z]` Laser Finger (5-Stage Overcharge + Combo `[F+Z]`):**
     - `0.35s` (`7t`) initial delay before `LV 1`, then `LV 1..5 MAX` (`7 / 15 / 25 / 37 / 51t`, auto-release `67t`) with HUD-2 5-pip meter and locked forward right-arm aim (3rd-person, 1st-person, and Epic Fight `BIPED_CROSSBOW_AIM`).
     - Auto-marks hit enemies for unlimited-distance `[X]`/`[C]`.
     - **Airborne after `[F]` + Hold `[Z]`:** *Continental Sweep Laser (`73` blocks, 15 points)* — carves 2b trench, fast `1t/point` `+` flash wave, 15 sequential golden dome detonations + slow-fall.
  2. **`[X]` Light-Speed Kick:** Teleports to latest marked enemy (any distance, safely cancelled if boxed in) or scans `20b` ahead; deals `22.0` armor-piercing dmg + marks + **Conqueror's Haki (`FX_CONQUEROR_HAKI`)** on hit.
  3. **`[C]` Yata no Kagami (Dual Trigger):**
     - **Hold (`>= 0.35s`):** 5 wide/high 12-petal Sun-Mirrors (`54b`, dashed guide Frame 1, beams reflect sequentially every `6t`, auto-homes marked targets in `68b`, followed by **2nd sequential `+` dome detonation at all 5 mirrors**).
     - **Tap (`< 0.35s`):** Teleports `A → B → C` (6t spacing, Slowness 6 lock), kicks final target skyward (`vy=1.68`), teleports above & behind, **hovers `1.0s` (`20t`) charging finisher laser** with Cast Bar, fires piercing beam + backward recoil + slow-fall + sequential `+` detonations.
  4. **`[G]` Solar Flash:** `20b` circular burst hitting up to **3 nearest targets** (`18.0` dmg, **True Stun `2.5s`** locking movement/AI/attacks with spinning 3D `pika_stun_icon.png` overhead, + applies Light Mark).
  5. **`[V]` Yasakani no Magatama:** Instant aerial teleport (`+12–18b`) → `1.0s` (`20t`) hover charge (Cast Bar) → fires `32` sleek lasers from wide semicircular fan behind back → slow-fall.
  6. **`[R]` Light Clones (v7.4.4 Egghead Rework):** Splits into **6 articulated 3D Light-Sword Clones** wielding *Ama no Murakumo* (`10s`, Mana `380`, CD `34s`, `Speed II`, `-25%` CD) in a staggered 3D V-wing formation. Every `0.6s`, 3 clones physically blitz-dash through enemies in `26b` (`FX_CLONE_SLASH` + crescent sword arcs + auto-Mark). **Recast `[R]` (*Omnislash Convergence*):** Teleports all 6 clones into a 6-point hexagon around Marked/aimed target (`40b`), executes 6 crisscrossing slash beams, and finishes with a giant 4-phase Solar Cross Implosion + 350ms Sakuga.
  7. **`[F]` Light-Step (5 Stacks):** `35 MP` (bypasses GCD), teleports `16b` along look vector; hovering in air locks upright standing pose (`HumanoidModelMixin` + Epic Fight `BIPED_IDLE`) and enables `[F+Z]` 73b sweep.
  8. **`[B]` TENRAI (Ultimate — `100% Solar Radiance`):** Ascends `+18–24b`, opens **36 glowing `+` sky stars** over `5.0s` (`100t`), rains **`80` chaotic meteor-shower lasers over `4.0s`** (`t=101..180`), finishes with central solar pillar (`R=18, D=7.0`, `48` flying blocks, `0.5s` Sakuga).

---

## 3. Critical Invariants (Do Not Break)
- **Zero hard imports** for Epic Fight / Photon / GeckoLib.
- **No `setNoGravity(true)`** in Pika or Hie (use velocity clamping + `fallImmuneTicks` / `slowFallTicks`).
- **`RenderType.eyes(...)` uses additive `(GL_ONE, GL_ONE)`:** always multiply fade/intensity into **RGB**, not just alpha; keep 4 corners of additive PNGs strictly `(0,0,0,0)`.
- **Cooldown sync:** always sync when `dirty` in `onPlayerTick` so HUD never sticks at `0.1s / 1`.
- **Clean extract:** delete old `src/` before extracting a new release ZIP to avoid stale `.java` files.
