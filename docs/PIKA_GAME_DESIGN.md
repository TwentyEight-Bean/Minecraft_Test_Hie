# PIKA PIKA NO MI — Game Design Summary

- **Identity:** Light Speed Assassin / Precision Laser Marksman.
- **Core Loop:** Mark targets via `[X]` Light Speed Kick, `[G]` Solar Flash, or `[Mouse 4]` Manual Lock → exploit marks via `+15%` next-laser bonus on `[Z]` Laser Finger, priority targeting on `[V]` Yasakani no Magatama, or ordered 3-target assassination on `[C]` Photon Execution → build `Photon Energy` (`0..1000`) to unlock `[R]` Light Clones (`720`) or `[B]` Tenrai (`1000`, `35s` shared Ultimate Lockout).
- **Safety Guarantees:** `SafeTeleportService` validates WorldBorder, loaded chunks, and full player AABB at `<= 0.25b` steps; no permanent `setNoGravity`; `Ama no Murakumo` uses transactional NBT Stash/Restore preventing item loss or duplication.
