# PIKA PIKA NO MI — Known Limitations & Notes

1. **Vanilla Layered Audio:** Custom `.ogg` sound files are not included; `PikaAudio` uses vanilla MC 1.20.1 sound layers until custom `.ogg` files + `sounds.json` are added.
2. **Client-Side Light Clones Silhouette:** `PikaProceduralMeshes.renderLightClones` renders lightweight golden humanoid box silhouettes rather than full skinned player-model duplicates to guarantee zero entity lag and zero shader conflict.
3. **Photon Glide Steering:** Server-authoritative blinks follow the player's camera look vector (`getLookAngle()`) with 0.25b swept AABB validation rather than trusting arbitrary client WASD coordinates.
4. **Protocol Version Bump:** `MaguNetwork.PROTOCOL` was bumped from `"5"` to `"6"` for Pika packets; client and server must both run `v7.0.0`.
