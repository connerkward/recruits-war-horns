# Recruits: War Horns (`recruitswarhorns`), NeoForge 1.21.1

Officer's calls for Villager Recruits (required). Officer's Horn, Boatswain's Whistle and vanilla goat horns order your recruits: Volley, Line Formation, Rally, Hold, Charge. Sounds are vanilla goat horn sounds.

Build: put `recruits-1.21.1-1.15.2.jar` in `libs/` (compile-only, gitignored), then `./gw build` (JDK 21). Tests cover the pure logic (hearing range, formations, call mapping).
Tools: `tools/gen_textures.py` (item textures, stdlib), `tools/gen_icon.py` (listing icons, Pillow). MIT, see LICENSE.
The 1.20.1-only "Recruits- Horns of War Addon" is unrelated; nothing is copied from it.
