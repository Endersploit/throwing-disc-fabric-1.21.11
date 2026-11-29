# Throwing Disc (Fabric, Minecraft 1.21.11)

The returning throwing disc revealed at TwitchCon San Diego 2026 (planned for the first game drop of 2027), in wooden, stone, copper, iron, golden, diamond and netherite.

## Reference (what the reveal shows)
- Thrown by right-click, no charge, no cooldown, from either hand; returns to the hand it left.
- Flies straight (no gravity), spinning, in the direction you look; short range.
- Pierces every mob in its path (damage + knockback) and hits again on the way back.
- Returns in about 1 second unless it ricochets; ricochets off hard blocks, going faster and staying airborne longer each bounce.
- Breaks decorated pots like other projectiles.
- Damage matches the sword of the same material (wooden 4, stone 5, copper 5, golden 4, iron 6, diamond 7, netherite 8). Textures are the community recreations from the Minecraft Wiki, matched to the reveal.
- Recipes: four ingots/diamonds in a plus shape (centre empty); netherite via smithing (netherite upgrade template + diamond disc + netherite ingot).

Details Mojang has not shown (sounds, exact speeds, durability) use closest vanilla-style values; tune constants in `ThrowingDiscEntity`/`DiscTier`.

## Server-authoritative
All movement, collision, damage and returning run on the server; clients only render the entity along its synced velocity. The item is removed on throw and handed back on catch (or dropped if the thrower dies/leaves). Creative throws never consume the disc.

## Build
JDK 21 + Gradle 9.2: `gradle build` -> `build/libs/throwing-disc-1.0.0.jar`. GitHub Actions builds on every push and uploads the jar; tag `vX.Y.Z` to publish a release.
Requires Fabric Loader 0.18.4+ and Fabric API 0.141.6+1.21.11 (or newer for 1.21.11).
