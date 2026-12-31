# CUC Iron Man — Fabric 1.21.1

A lightweight Fabric mod project for Minecraft 1.21.1, Java 21.

## Build a JAR automatically from Android / without a PC
1. Download and extract this ZIP.
2. Create a GitHub repository and upload the contents of this folder (including hidden `.github` folder).
3. Commit the files. GitHub Actions will start automatically; you can also use Actions → Build CUC Iron Man → Run workflow.
4. Open the completed workflow run and download the `CUC-Iron-Man-Fabric-1.21.1` artifact.
5. Extract that artifact ZIP; the `.jar` inside is the mod.
6. Install Fabric Loader for Minecraft 1.21.1 and put the mod JAR plus Fabric API JAR in your `mods` folder.

## Features included
- Arc Reactor item right-click toggles suit mode, plays sound and creates particles.
- Suit Gantry block toggles suit when stepped on.
- Suit mode grants flight (server synced ability) and a small JARVIS HUD.
- Repulsor item raycasts and damages the first living target in range.
- Unibeam deals a stronger ray hit and has a cooldown.
- Clamped flight camera roll/pitch effect.
- Story advancement JSON chain: Mark I → Mark III → Arc Upgrade → Nanotech.

## Current scope
This is a lightweight gameplay mod foundation, not a complete movie-like campaign, custom 3D armor renderer, or automatically generated metropolis. The suit state is represented by flight ability and HUD; custom armor visuals/cinematic story/city structures can be added as future content.

No TODO placeholders are included. Build is intended to be verified by GitHub Actions.
