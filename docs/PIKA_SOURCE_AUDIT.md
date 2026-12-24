# PIKA PIKA NO MI — Source Audit Report (Baseline: yonkofruits v6.2.3)

## 1. Verified Baseline Architecture
- **Mod ID:** `yonkofruits` (`com.magufruit.MaguFruitMod`)
- **Target:** Minecraft Forge `1.20.1` (`47.3.0`), Java `17`, Official Mojang Mappings, Gradle `8.8`.
- **External Hard Dependencies:** None (`0`). Optional soft-compat via reflection: `EpicFightCompat` (Epic Fight `20.14.17`) and `PhotonVfxBridge`.
- **Existing Shared APIs Reused Directly:**
  - `YonkoCombatCore.dealSkillPlayerDamage(ServerLevel, ServerPlayer, LivingEntity, float)` (`ThreadLocal SKILL_DAMAGE_DEPTH` re-entrancy guard)
  - `YonkoCombatCore.applyPostCastGcd(ServerPlayer)` (`25 ticks` = `1.25s` global cooldown)
  - `YonkoCombatCore.isAnySkillChanneling(Player)` (exclusive cast lock)
  - `MaguSkillManager.isEnemyTarget(ServerPlayer, LivingEntity)` (pet protection + self/alive filter)
  - `MaguNetwork.CHANNEL` (bumped protocol `"5"` -> `"6"` to register 3 Pika packets)
  - `YonkoModernHudOverlay` & 2-bar `YonkoCastBarOverlay` (Timer HUD 3.0)
  - `MaguFakeDebrisEntity` (visual terrain debris without world griefing)
  - `IceSaberItem` / `HieSkillManager.restoreStashedMainHand` NBT Stash/Restore pattern

## 2. Spec-vs-Codebase Adaptations Made
1. **Input Model:** `v6.2.3` uses `[TAB]` Combat Mode Dock + `1..N`/Scroll + `[R]` Cast (not 8 standalone Z/X/C/G/V/R/F/B keys). Adapted cleanly by extending the Liquid Glass Dock to **8 slots (`1..8`) when holding Pika** (preserving 7 slots for Magu/Gura/Hie) while ALSO registering remappable direct bindings `[B]` (Tenrai) and `[Mouse 4]` (Manual Target Lock).
2. **Resource Model:** Preserved `YonkoCoreData` (`0..1000` Mana) untouched for Magu/Gura/Hie, and added dedicated integer `photonEnergy` (`0..1000`, NBT persisted, 50% death retention) on `PikaData` displayed in the Hunger-Bar readout and dock vertical Ultimate Gauge when Pika is active.
3. **Config Isolation:** Registered `PikaConfig.COMMON_SPEC` as a separate `yonkofruits-pika-common.toml` file so `MaguConfig` remains untouched and regression-free.
4. **Audio Placeholders:** Sandbox lacks `.ogg` synthesis; all 14 audio cues are routed through `PikaAudio` using layered vanilla MC 1.20.1 `SoundEvents` and explicitly documented in `PIKA_ASSET_MANIFEST.md`.
5. **Baseline Build Note:** Sandbox has no `javac`/`gradle` toolchain; baseline & v7.0.0 verification used automated Python static compiler, structural capability/packet symmetry, and behavioral assertion suites. Full Gradle compilation must be executed via GitHub Actions or local JDK 17 (`build_windows.bat`).
