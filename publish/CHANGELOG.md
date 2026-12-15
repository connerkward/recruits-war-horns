# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Jar name: `recruits-warhorns-1.21.1-neoforge-<version>.jar`.

## [0.1.0]

First release, for Minecraft 1.21.1 on NeoForge. Needs Villager Recruits 1.15.2 or newer.

### Added
- Officer's Horn and Boatswain's Whistle: hold to blow a 2 s call, sneak + use to change it. Calls: Volley, Line Formation, Rally, Hold, Charge.
- Vanilla goat horns issue calls (Ponder Hold, Sing Rally, Seek Charge, Feel Line, Admire Volley).
- Sounds are the vanilla goat horn sounds; no audio is shipped.
- Orders reach `orderRange` blocks (default 64), less 8 per solid block in the way (at most 6).
- Config `config/tradewind_war_horns-common.toml`; op commands `/recruitswarhorns blow` and `/recruitswarhorns recruits`.

### Notes
- Install on both client and server.
- Factored out of a private modpack's civ-layer mod; ship contexts and caravan circles from there are not included.
