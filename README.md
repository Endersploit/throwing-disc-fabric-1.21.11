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

Durability matches the sword of the same material (wooden 59, stone 131, copper 190, iron 250, golden 32, diamond 1561, netherite 2031). A throw costs 1 durability and each ricochet costs 0.5 (an odd leftover half is carried on the item); a disc at 0 breaks. Repair with the tier's material in an anvil/grindstone.

Details Mojang has not shown (sounds, exact speeds) use closest vanilla-style values; tune constants in `ThrowingDiscEntity`/`DiscTier`.

## Server-authoritative
All movement, collision, damage and returning run on the server; clients only render the entity along its synced velocity. The item is removed on throw and handed back on catch (or dropped if the thrower dies/leaves). Creative throws never consume the disc.

## Install
1. Install Fabric Loader 0.18.4+ and [Fabric API](https://modrinth.com/mod/fabric-api) for Minecraft 1.21.11.
2. Drop the jar from the [latest release](../../releases/latest) into `mods/`. **Both the server and every client need the mod** (it adds new items and an entity).
3. Items are in the Combat creative tab or craftable (see below).

## Disclaimer
Unofficial fan implementation based on Mojang's public reveal. Not affiliated with or endorsed by Mojang or Microsoft. Textures are original recolors/downscales of the community recreation shown on the Minecraft Wiki.

## Testing
`gradle runTestClient` launches a real client with a scripted test (src/gametest) that throws a disc at a pig in front of a stone wall: verified rendering, throw, ricochet, damage and return to the main hand on 1.21.11.

## Build
JDK 21 + Gradle 9.2: `gradle build` -> `build/libs/throwing-disc-1.0.0.jar`. GitHub Actions builds on every push and uploads the jar; tag `vX.Y.Z` to publish a release.
Requires Fabric Loader 0.18.4+ and Fabric API 0.141.6+1.21.11 (or newer for 1.21.11).
