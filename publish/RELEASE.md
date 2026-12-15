# Manual release checklist: recruits-warhorns 0.1.0 (NeoForge 1.21.1)

Jar: `recruits-warhorns-1.21.1-neoforge-0.1.0.jar` from `gradle.properties` (`mod_version=0.1.0`), JDK 21. Record `shasum -a 512 build/libs/*.jar`.

## Before upload
1. Live test: boot a server and client with Villager Recruits + this mod, hire recruits, blow each call (not done as of 2026-12-15; unit tests cover only the pure logic).
2. `python3 tools/publish/publish.py recruits-warhorns --dry-run` and `python3 tools/publish/export.py recruits-warhorns`.
3. Build with `libs/recruits-1.21.1-1.15.2.jar` present; `unzip -p <jar> META-INF/MANIFEST.MF | grep Implementation-Version` prints 0.1.0.
4. Gallery shots (coordinator), public repo `connerkward/recruits-warhorns`, slug recheck.

## Modrinth / CurseForge
Fields are in `MODRINTH.md` and `CURSEFORGE.md`. Required dependency: Villager Recruits (Modrinth `villager-recruits`, CurseForge `recruits`).

## Risks
- Villager Recruits is All Rights Reserved: compile-only here, nothing of it shipped. Its internals (`setHoldPos`, `setFollowState`, shot code) can change between versions; tested against 1.15.2 only.
- Not live-tested in a real client yet.
