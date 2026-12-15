# Modrinth listing: Recruits: War Horns

Field values for the project and version forms (the upload script reads `publish.json`). Slug `war-horns-for-recruits`: `GET https://api.modrinth.com/v2/project/war-horns-for-recruits` returned 404 (free) on 2026-12-15.

## Project
- Title: Recruits: War Horns
- Slug: `war-horns-for-recruits`
- Summary: Blow an Officer's Horn or a vanilla goat horn and your Villager Recruits obey: Volley, Line Formation, Rally, Hold, Charge. Uses vanilla goat horn sounds.
- Categories: game-mechanics, equipment. Environment: required on client and server. License: MIT
- Source and issues: https://github.com/connerkward/recruits-warhorns (proposed, not created yet)
- Icon: `publish/icon-512.png`

## Version form
- Version `0.1.0`; name `Recruits: War Horns 0.1.0`; type beta; NeoForge; 1.21.1
- File: `recruits-warhorns-1.21.1-neoforge-0.1.0.jar`
- Dependencies: Villager Recruits (`villager-recruits`, project id `WOg9lm4u`) required
- Changelog: the 0.1.0 section of `CHANGELOG.md`

## Description (markdown body)

**Recruits: War Horns** gives your **Villager Recruits** officer's calls. Hold right-click on an Officer's Horn for two seconds and every recruit you own within earshot obeys. All sounds are vanilla goat horn sounds.

**Requires Villager Recruits (1.15.2 or newer) and NeoForge 1.21.1, on both client and server.**

### The five calls
Sneak + right-click cycles the call (shown in the item name); right-click and hold blows it.
- **Volley**: ranged recruits pick a target in front of you and all fire in the same tick; melee recruits hold and raise shields.
- **Line Formation**: a two-rank line facing your way. Shields, pikes and other melee in front, bows, crossbows and guns behind, horsemen on the flanks.
- **Rally**: a ring around you, facing out, sized to the number of recruits.
- **Hold**: stand where you are.
- **Charge**: aggressive, each recruit given one of the hostiles in front of you.

### Items
- **Officer's Horn**: goat horn + 2 copper ingots + red wool. Heard 128 blocks, 4 s cooldown.
- **Boatswain's Whistle**: iron ingot + iron nugget + chain. The same calls at a higher pitch, heard 96 blocks, 3 s cooldown.
- Both also turn up (6%) in pillager outpost, shipwreck and buried treasure chests.
- **Vanilla goat horns work too**: Ponder = Hold, Sing = Rally, Seek = Charge, Feel = Line Formation, Admire = Volley. Call, Yearn and Dream stay plain goat horns.

### Rules
- The blower can't attack while blowing (2 s). Letting go early cancels the call.
- Only your own recruits obey. Orders reach 64 blocks by default; each solid block between you and a recruit takes 8 blocks off, up to 6 blocks.
- Other players beyond 24 blocks get an action-bar line with the horn's compass direction.

### Config and commands
`config/tradewind_war_horns-common.toml`: `orderRange` (64), `goatHornCalls` (true), `compassHint` (true). Op commands: `/recruitswarhorns blow <player> <officer|whistle> [call]` and `/recruitswarhorns recruits <player>`.

### Notes
- Sounds are the vanilla goat horn sounds only; item art is drawn for this mod.
- The existing "Recruits- Horns of War Addon" by Knightmare_Broke is 1.20.1 only; this mod is separate and shares no code or assets with it.
- Not affiliated with Villager Recruits or talhanation. No code or assets from it are included. MIT licensed.
