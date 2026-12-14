# DreamCraft Phase 0/1 Process Log

Built 2026-12-14 after Cassidey yes. Mob first, Git-updateable, update as we go.

## Done in order
- Read Law III plan; searched skills (Bedrock add-on, pack verification).
- Minimal Kotlin Compose app: home screen, starter quadruped semantic model (root/body/head/tail/4 legs, ears, muzzle), bone list.
- Exporter generates .mcaddon containing BP+RP .mcpack: manifests, behavior entity, client entity, geometry from semantic model, render controller, idle/walk animations, generated texture PNG, lang, spawn egg colors.
- Share/open intent via FileProvider; update check stub against GitHub Releases API + releases link; version 0.1.0.
- GitHub Actions workflow: push/PR/manual/tag builds debug APK artifact; v* tag publishes release APK.

## Judgment calls
- No SceneView/3D yet: Phase 1 riskiest proof is export imports/spawns in Minecraft; bone list stands in for viewport.
- No Gradle wrapper jar committed; Actions setup-gradle 8.9 provides Gradle. Local build needs Gradle+JDK17+Android SDK.
- Debug APK for install testing; release signing later before public distribution.
- Fixed manifest UUIDs, version 0.1.0; auto-bump on export is Phase 2+ work.

## Struggles
- No Java/Android SDK on Kal computer, so local compile impossible; Actions is build proof.
- GitHub connector cannot create repos; Cassidey created public repo and selected it for Muse app.

## Defects / unverified
- NOT Minecraft tested, NOT phone tested. Candidate only until Cassidey imports, spawns Starter Pup, sees idle/walk.
- Texture is placeholder generated pattern; eyes marks approximate.
- Update check only reports latest tag; no in-app download/install yet.
- No modeling/paint/animate UI, mailbox, validator yet (Phases 2-6).

## Phone test
1. Install APK from Actions artifact or release.
2. Open DreamCraft, tap Export .mcaddon, choose Minecraft.
3. Create/open world, enable both packs, spawn egg /summon dreamcraft:starter_pup.
4. Report import errors, look, movement.

## v0.1.1 export + updater fix 2026-12-14
- Bug: ACTION_SEND octet-stream chooser did not show Minecraft (Minecraft registers VIEW for mcaddon).
- Fix: save Downloads/DreamCraft via MediaStore, ACTION_VIEW explicit com.mojang.minecraftpe mime variants, generic VIEW chooser, SEND fallback, saved path status.
- Updater: GitHub releases/latest, APK asset download with % progress, install intent package-archive, same debug signing preserves data. No release yet = plain message; v* tag publishes release via workflow.
- Unverified until phone: Minecraft direct open, updater install prompt.
- Compile failure run 49303586567 (2026-12-14): OutlinedButton(enabled=…, onClick=…, Modifier) mixed named/positional args out of order — Kotlin compile error. Fixed to onClick/modifier/enabled named order; Export Button modifier named too. No local Java/SDK, Actions re-verifies.

## v0.1.2 mcaddon invalid zip fix 2026-12-14
- Phone: Minecraft opened export, said not a valid zip archive.
- Cause hypothesis: Java ZipOutputStream DEFLATED streaming writes data descriptors; Minecraft importer strict zip reader rejects.
- Fix: STORED entries preset size+CRC inner BP/RP and outer mcaddon, finish/flush, self-verify reopen outer+nested ZipFile read all entries CRC + manifest present before Minecraft intent. Pack version 0.1.2.
- Local replica stored nested zip unzip -t OK. Minecraft import still phone gate.
