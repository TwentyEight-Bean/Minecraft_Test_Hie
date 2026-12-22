# Yonko Devil Fruits v5.0.0 — Architecture & UI Redesign Notes

## Mana HUD Anchor (Note for Future Custom UI Redesign)
- File: `src/main/java/com/magufruit/client/hud/YonkoModernHudOverlay.java`
- Anchor: `manaX = w / 2 + 10; manaY = h - 50;` (centered across the 81px Hunger Bar width).
- Data source: `player.getCapability(YonkoCoreProvider.CORE_DATA).getEnergy()` (`0..1000`), synced by `SyncYonkoCoreS2C`.
- Skill Icons Placeholder: Slots `1..7` in `HUD_MODERN_DOCK` are `24x24` Liquid Glass squares showing `"1".."7"`; ready to swap directly to `gg.blit(...)` icon textures later.

## Soft-Compat Hooks
- Epic Fight: `com.yonkofruits.client.compat.EpicFightCompat` + `data/yonkofruits/capabilities/weapons/{murakumogiri,ice_saber}.json`.
- Photon: `com.yonkofruits.client.compat.PhotonVfxBridge.tryPlayOverride(skillId, worldPos)`.
