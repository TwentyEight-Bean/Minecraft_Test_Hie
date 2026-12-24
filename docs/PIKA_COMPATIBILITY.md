# PIKA PIKA NO MI — Compatibility Matrix

- **Minecraft / Forge:** Java 17 · Forge 1.20.1 (`47.3.0`), Official Mojang Mappings.
- **External Dependencies:** Zero mandatory external dependencies (no GeckoLib, no LDLib, no Fabric, no NeoForge).
- **Epic Fight `20.14.17` (Soft Dependency):**
  - Weapon datapack: `data/yonkofruits/capabilities/weapons/ama_no_murakumo.json` (`epicfight:tachi`).
  - Stationary/ranged abilities (`Z` Laser Finger, `V` Yasakani, `B` Tenrai) map strictly to non-lunging casting poses (`BIPED_CAST_SPELL` / `BIPED_CHARGE` / `BIPED_HOLD_TACHI`).
  - Dash/strike abilities (`X` Kick, `C` Execution) map to movement strikes (`FIST_DASH` / `SWEEPING_EDGE`).
  - Standalone fallback: `HumanoidModelMixin` provides full vanilla animations when Epic Fight is absent or in Mining Mode.
- **Shaders & Multiplayer:** No external shader required; server-authoritative damage/teleport/cooldowns; compact seeded VFX packets sent only to nearby clients (`PacketDistributor.NEAR`).
