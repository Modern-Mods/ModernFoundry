## 2026-08-16 - Build and release ModernFoundry with Hilt

**Prompt / Task**
- Build the latest ModernFoundry JAR on push, build Hilt as the source dependency, and publish both projects as latest GitHub releases.

**What Changed**
- Added the ModernFoundry GitHub Actions workflow for the `Neo/1.21.1` branch.
- Corrected Hilt's workflow to run from `main`, use the Hilt release name, exclude source JARs, and mark each release as latest.
- The ModernFoundry workflow checks out Hilt beside the project, builds Hilt first, then runs the ModernFoundry build against the same included-build checkout.

**Steps Taken**
- Inspected `settings.gradle`, `build.gradle`, `gradle.properties`, the existing Hilt workflow, and both repositories' branch/remotes.
- Added version-derived release tags and exact main-JAR verification before publishing.

**Architecture / Module Ownership**
- Relevant class/module change: `.github/workflows/build.yml` in ModernFoundry and Hilt.
- Owning module/system: GitHub Actions build and release automation.
- Existing logic reused or extracted: Gradle wrappers, the existing Hilt included-build substitution, and Hilt's existing release workflow.
- Net line change: workflow and documentation additions; no Java source changes.
- New files: ModernFoundry `.github/workflows/build.yml`.
- Build files updated: none.

**Rationale / Tradeoffs**
- Hilt remains the source dependency and is checked out from `main` so ModernFoundry compiles against the exact Hilt source built in that run.
- Releases use unique build tags and GitHub's `--latest` flag; the workflow does not maintain a mutable `latest` tag.

**Build / Validation**
- Production build or compile-only check: `Hilt\gradlew.bat clean build --console=plain --no-daemon` and `ModernFoundry\gradlew.bat clean build --console=plain --no-daemon` both passed under Java 21.
- Exact artifacts verified: `Hilt/build/libs/Hilt-1.21.1-1.12.jar` and `ModernFoundry/build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`.
- Workflow YAML was parsed successfully; `git diff --check` passed in both repositories.
- Manual validation: GitHub Actions release execution was not run locally; it requires a push or manual dispatch on GitHub.
- Tests created or run: Gradle `check` ran as part of both builds; Hilt emitted existing Java deprecation warnings and ModernFoundry emitted existing Java/NeoForge deprecation warnings.

## 2026-08-16 - Avoid duplicate same-version releases

**Prompt / Task**
- Keep building on every push, but create a release only when a new Hilt or ModernFoundry build number/version is introduced.

**What Changed**
- Changed release tags from GitHub run-number tags to `v<mod_version>` tags.
- Added a GitHub release existence check so repeated pushes with the same version build normally but skip release creation.
- Updated release titles and README guidance to make `mod_version` the release/build-number control.

**Steps Taken**
- Reused the existing version extraction steps and `gh release` publishing path.
- Applied the same duplicate-release guard to Hilt and ModernFoundry workflows.

**Architecture / Module Ownership**
- Relevant class/module change: `.github/workflows/build.yml` in ModernFoundry and Hilt.
- Owning module/system: GitHub Actions release gating.
- Existing logic reused or extracted: `gradle.properties` `mod_version` and GitHub CLI release lookup.
- Net line change: release gating and documentation updates; no Java source changes.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- `mod_version` is already part of each shipped JAR filename, so it is the existing build-number source of truth.
- A version gets one immutable release tag; pushing source changes without incrementing the version cannot create another release.

**Build / Validation**
- Production build or compile-only check: not rerun; this change only gates the release step after the already-passing Gradle builds.
- Manual validation: GitHub release lookup/publish was not run locally against the repositories; it requires GitHub Actions credentials.
- Tests created or run: workflow YAML was parsed successfully and `git diff --check` was run.

## 2026-08-16 - Fix Gradle wrapper permissions in GitHub Actions

**Prompt / Task**
- Fix the ModernFoundry GitHub workflow failure reporting `./gradlew: Permission denied` while building Hilt.

**What Changed**
- Added a wrapper-permission step that runs `chmod +x` for both `Hilt/gradlew` and `ModernFoundry/gradlew` before either build.

**Steps Taken**
- Used the workflow log to identify the failing command and inspected both repositories' tracked wrapper modes.
- Confirmed both wrappers are tracked as mode `100644`, so executable permission cannot be assumed on the Ubuntu runner.

**Architecture / Module Ownership**
- Relevant class/module change: ModernFoundry `.github/workflows/build.yml`.
- Owning module/system: GitHub Actions Linux build setup.
- Existing logic reused or extracted: the existing Hilt and ModernFoundry Gradle wrappers.
- Net line change: one workflow step; no Java source changes.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The permission fix is applied once at the workspace root and covers both checked-out repositories before the included-build chain starts.

**Build / Validation**
- Production build or compile-only check: not rerun; the failure occurred before Gradle started and the fix only changes runner permissions.
- Manual validation: GitHub Actions rerun is still required to confirm the remote runner proceeds past Hilt.
- Tests created or run: tracked mode inspection, workflow YAML parse, and `git diff --check`.

## 2026-08-16 - Build ModernFoundry against released Hilt

**Prompt / Task**
- Build only ModernFoundry in its workflow, use the latest Hilt release, and publish only new ModernFoundry versions.

**What Changed**
- Removed the Hilt checkout and Hilt Gradle build from the ModernFoundry workflow.
- Added latest Hilt release-JAR download through the GitHub API.
- Added the `use_hilt_release` Gradle path for CI while preserving the existing local `../Hilt` included-build path.

**Steps Taken**
- Traced `settings.gradle` and the Hilt dependency declaration before removing the sibling checkout.
- Added a CI-only `libs/Hilt-latest.jar` dependency and updated the README workflow description.

**Architecture / Module Ownership**
- Relevant class/module change: `settings.gradle`, `build.gradle`, and `.github/workflows/build.yml`.
- Owning module/system: ModernFoundry dependency resolution and GitHub Actions build workflow.
- Existing logic reused or extracted: local Hilt included-build substitution remains unchanged unless `-Puse_hilt_release=true` is supplied.
- Net line change: CI dependency path and workflow simplification; no Java source changes.
- New files: none.
- Build files updated: `settings.gradle` and `build.gradle`.

**Rationale / Tradeoffs**
- CI now validates ModernFoundry against the Hilt artifact users would consume, avoiding repeated Hilt compilation during Foundry-only work.
- A Hilt release must exist; the workflow fails clearly if GitHub has no latest Hilt JAR.

**Build / Validation**
- Production build or compile-only check: pending after the CI release-JAR path is exercised locally.
- Manual validation: GitHub Actions execution pending.
- Tests created or run: workflow YAML parse and `git diff --check` pending after the edit.

## 2026-08-16 - Build ModernFoundry without building Hilt

**Prompt / Task**
- Make pushes build a fresh ModernFoundry and stop building Hilt as part of the ModernFoundry workflow.

**What Changed**
- Pinned `hilt_version` to the published Hilt `1.12` release and resolved it from a downloaded JAR.
- Removed the sibling Hilt included build and the Hilt checkout/build workflow steps.
- Kept the existing version-based release guard so only a new ModernFoundry `mod_version` creates a release.

**Steps Taken**
- Audited ModernFoundry's Hilt imports and required `hilt` metadata before changing dependency resolution.
- Updated the workflow to fetch the exact Hilt asset, run `clean build` for ModernFoundry, and verify only the ModernFoundry JAR.

**Architecture / Module Ownership**
- Relevant class/module change: `gradle.properties`, `build.gradle`, `settings.gradle`, and `.github/workflows/build.yml`.
- Owning module/system: ModernFoundry dependency resolution and GitHub Actions release automation.
- Existing logic reused or extracted: the version-derived JAR path and existing `mod_version` release guard.
- Net line change: removed Hilt source-build orchestration; no Java source changes.
- New files: none.
- Build files updated: `gradle.properties`, `build.gradle`, and `settings.gradle`.

**Rationale / Tradeoffs**
- ModernFoundry still requires Hilt APIs, so the workflow fetches the published binary without compiling Hilt. Removing Hilt entirely would require migrating the existing `modernmods.hilt` source usage.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat clean build --console=plain --no-daemon` passed with the released `Hilt-1.21.1-1.12.jar` input.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar` (SHA-256 `9334ddd35801b3cb2bed51f572b95eecc2d6c3df4182ef4e1f946b8898c4701c`) and `META-INF/neoforge.mods.toml` are present.
- Manual validation: GitHub Actions execution pending.
- Tests created or run: Gradle `check`, Ruby YAML parse, and `git diff --check` passed.

## 2026-08-16 - Restore vanilla first-person tool animations

**Prompt / Task**
- Make Modern Foundry tools and weapons use vanilla-style equip/draw and first-person swing animations.

**What Changed**
- Updated `ModifiableItemClientExtension` so ordinary idle/equip/swing rendering falls through to NeoForge and vanilla `ItemInHandRenderer`.
- Kept the extension-owned bow, crossbow, spear, brush, and spin-attack transforms, while delegating `NONE`, `BLOCK`, and unsupported use animations to vanilla as well.

**Steps Taken**
- Read the repository instructions and confirmed no `TASK.md` exists in the checkout.
- Traced `IClientItemExtensions.applyForgeHandTransform` through the 1.21.1 NeoForge renderer and compared the tool model transforms with `neoforge:item/default-tool`.
- Removed the custom generic swing/equip transform path and reviewed the resulting diff.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/java/modernmods/modernfoundry/library/client/item/ModifiableItemClientExtension.java`; player-facing behavior documented in `README.md`.
- Owning module/system: client first-person item rendering.
- Existing logic reused or extracted: NeoForge's normal fall-through to vanilla `ItemInHandRenderer`; existing custom active-use transforms were retained.
- Net line change: 6 fewer lines in the client extension (8 added, 14 removed).
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Returning `true` for the ordinary branch prevented vanilla from applying its equip and swing transforms, so the mod's copied path could drift from vanilla behavior. Returning `false` restores the native renderer for the requested cases without removing custom draw-time behavior.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat clean build --console=plain --no-daemon` passed after restoring the ignored local `libs/Hilt-1.21.1-1.12.jar` build input.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; archive contains `ModifiableItemClientExtension.class` and `META-INF/neoforge.mods.toml`; SHA-256 `bec4b0d9fa7994f60963a8dddb29ff99c72f35fcf08080c1ae94b2c717173a6`.
- Manual validation: first-person client smoke testing was not performed; compare a Modern Foundry sword/pickaxe with vanilla items in-game for equip interpolation, swing, offhand, and active-use cases.
- Tests created or run: Gradle `check`/tests and `git diff --check` passed; no dedicated renderer test was added.

## 2026-08-16 - Fix Hilt item-layer UV sampling

**Prompt / Task**
- Patch Hilt's shared item-layer renderer and rebuild Hilt and ModernFoundry.

**What Changed**
- Updated `HiltItemLayerModel.buildSideQuad` to use normalized per-side UV coordinates with a 0.1-pixel inset.
- Corrected the `FaceData` index stride from `vMax` to `uMax` for non-square textures.
- Preserved the existing 7.5/16 to 8.5/16 extrusion depth and unculled tool quads.
- Rebuilt Hilt, synchronized `libs/Hilt-1.21.1-1.12.jar`, and rebuilt ModernFoundry.

**Steps Taken**
- Confirmed the 1.21.1 `TextureAtlasSprite#getU/getV` contract is normalized and traced all tool layers through Hilt's item-layer model.
- Applied the Hilt-adapted side-quad and `FaceData` fixes.
- Ran clean Hilt and ModernFoundry Gradle builds and verified the resulting artifacts and hashes.

**Architecture / Module Ownership**
- Relevant class/module change: `Hilt/src/main/java/modernmods/hilt/client/model/util/HiltItemLayerModel.java`; ModernFoundry consumes the resulting local Hilt JAR.
- Owning module/system: Hilt client item-layer model baking and ModernFoundry tool/weapon model rendering.
- Existing logic reused or extracted: existing Hilt quad construction, front/back winding, and tool model depth were retained.
- Net line change: Hilt renderer +51/-16; no ModernFoundry Java source changes for this fix.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The old side-quad path converted normalized coordinates back to legacy 0..16 values, causing atlas bleeding and incorrect perimeter sampling. Explicit side cases keep the fix local to the shared renderer.

**Build / Validation**
- Production build or compile-only check: Hilt `clean build` passed with 47 existing deprecation warnings; ModernFoundry `clean build` passed with 100 existing deprecation warnings.
- Exact artifacts verified: `Hilt-1.21.1-1.12.jar` SHA-256 `fca30abe9e401c78e52b42ff89755049a041e19b33f7b18881240be3d83a9d0a`; `ModernFoundry-1.21.1-4.0.1-NeoForge.jar` SHA-256 `056b519d4cd8929c37fb7a7885d38d228fe8b0723f3e87e003197f99f3e3a6dd`.
- Manual validation: client visual smoke testing was not performed; verify tools and weapons in-game, including transparent and non-square textures.
- Tests created or run: Hilt test task was `NO-SOURCE`; ModernFoundry `test` and `check` passed; `git diff --check` passed.

## 2026-08-16 - Restore native tool and weapon re-equip timing

**Prompt / Task**
- Make Modern Foundry tools and weapons draw with the same delayed equip behavior as vanilla tools and weapons instead of appearing immediately.

**What Changed**
- Removed the `ModifiableItem` and `ModifiableLauncherItem` overrides that replaced NeoForge's native re-equip predicate.
- Modifiable tools and launchers now inherit NeoForge's `!oldStack.equals(newStack)` equip decision, allowing `ItemInHandRenderer` to animate stack changes.
- Kept the existing material/modifier/attribute comparison for block-break reset behavior by calling it directly from `shouldCauseBlockBreakReset`.

**Steps Taken**
- Read the repository instructions and confirmed `TASK.md` is absent.
- Traced `ItemInHandRenderer.tick` through `ClientHooks.shouldCauseReequipAnimation` and `IItemExtension`.
- Compared the vanilla default predicate with Modern Foundry's semantic comparison and removed only the equip override.
- Built the matching local Hilt 1.13 dependency required by the existing worktree version, then rebuilt Modern Foundry.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/java/modernmods/modernfoundry/library/tools/item/ModifiableItem.java` and `src/main/java/modernmods/modernfoundry/library/tools/item/ranged/ModifiableLauncherItem.java`.
- Owning module/system: NeoForge item re-equip state and vanilla first-person hand rendering.
- Existing logic reused or extracted: NeoForge `IItemExtension` default re-equip behavior; Modern Foundry's existing tool-data comparison remains for block breaking.
- Net line change: 10 fewer lines across the two item classes.
- New files: none.
- Build files updated: none by this fix; the existing worktree Hilt 1.13 setting was used as-is.

**Rationale / Tradeoffs**
- Vanilla's first-person equip ramp is controlled by `ItemInHandRenderer` and only runs when `ClientHooks.shouldCauseReequipAnimation` reports a change. Modern Foundry's override treated equivalent tool data as unchanged, suppressing that ramp even when the equipped stack changed. Inheriting NeoForge's predicate restores vanilla timing without duplicating renderer transforms or changing tool serialization.

**Build / Validation**
- Production build or compile-only check: Hilt `gradlew.bat clean build --console=plain --no-daemon` passed; ModernFoundry `gradlew.bat clean build --console=plain --no-daemon` passed with existing deprecation warnings.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; archive contains `ModifiableItem.class`, `ModifiableLauncherItem.class`, and `META-INF/neoforge.mods.toml`; SHA-256 `c6318b7787434bc4d11a835fae2fb8700e2b9af8245509d6c6408266b83aad0d`.
- Manual validation: first-person client smoke testing was not performed; compare a Modern Foundry axe/sword with vanilla equivalents for draw interpolation and normal swing in-game.
- Tests created or run: ModernFoundry `test`/`check` ran as part of the build; `git diff --check` passed; no dedicated renderer test was added.

## 2026-08-16 - Synchronize current animation fix into Foundry instance

**Prompt / Task**
- Investigate why Modern Foundry tools still appeared to draw instantly after the first-person animation fix.

**What Changed**
- Replaced the stale `Foundry` Prism `ModernFoundry-1.21.1-4.0.1-NeoForge.jar` with the current build artifact.
- Confirmed the deployed artifact no longer contains `ModifiableItem.shouldCauseReequipAnimation` and therefore uses NeoForge's native re-equip predicate.

**Steps Taken**
- Compared the build, `Testing`, and `Foundry` JAR SHA-256 hashes.
- Inspected the deployed `ModifiableItem` class signatures before and after synchronization.
- Copied the exact current build to the explicit `Foundry` instance mod path and re-hashed it.

**Architecture / Module Ownership**
- Relevant class/module change: local Prism deployment artifact for the existing client animation fix.
- Owning module/system: NeoForge `ItemInHandRenderer` re-equip state and Modern Foundry client item behavior.
- Existing logic reused or extracted: existing source fix and built JAR; no new animation path.
- Net line change: no Java source change in this synchronization.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The tested `Foundry` instance was loading an older JAR, so further source animation edits would not affect that runtime. The explicit instance now uses the current artifact.

**Build / Validation**
- Production build or compile-only check: current build artifact was already produced by the preceding clean Modern Foundry build; its SHA-256 was verified as `c6318b7787434bc4d11a835fae2fb8700e2b9af8245509d6c6408266b83aad0d`.
- Manual validation: not performed; relaunch the `Foundry` Prism instance and compare equip interpolation and swing behavior in-game.
- Tests created or run: deployed-class signature inspection and `git diff --check` passed.

## 2026-08-16 - Repair seared melter and fuel tank crafting and harvesting

**Prompt / Task**
- Fix the empty `c:glass` ingredient shown when crafting the seared melter and seared fuel tank, and make both blocks breakable with a stone pickaxe.

**What Changed**
- Added the shipped `c:glass` item tag from the existing common glass subtags.
- Removed the seared melter and seared fuel tank from `c:needs_gold_tool` and added them to `minecraft:needs_stone_tool`.
- Added both blocks to `minecraft:mineable/pickaxe`.
- Updated the dormant tag providers so future data generation preserves the same behavior.

**Steps Taken**
- Read the repository instructions and confirmed `TASK.md` is absent.
- Traced the fuel-tank recipe's generic glass ingredient to the missing generated `c:glass` tag, and traced both blocks' harvest behavior to the existing gold-tier tags.
- Preserved unrelated worktree changes and added only the affected generated resources, providers, documentation, and required logs.

**Architecture / Module Ownership**
- Relevant class/module change: common item/block tag providers and generated data-pack tags under `src/generated/resources`.
- Owning module/system: smeltery recipe ingredients and NeoForge block harvest tags.
- Existing logic reused or extracted: existing glass subtags, `BlockTags.MINEABLE_WITH_PICKAXE`, and `BlockTags.NEEDS_STONE_TOOL`.
- Net line change: 25 lines added and 2 removed across the tag providers and generated tag JSON, excluding newline normalization.
- New files: `data/c/tags/item/glass.json`, `data/minecraft/tags/block/mineable/pickaxe.json`, and `data/minecraft/tags/block/needs_stone_tool.json`.
- Build files updated: none.

**Rationale / Tradeoffs**
- The common tag is defined once so every existing `Tags.Items.GLASS` recipe works, while the harvest change is limited to the two reported blocks and does not rebalance the other seared tanks or controllers.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat clean build --console=plain --no-daemon` passed in 5m 50s with existing deprecation warnings.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; archive contains the `c:glass`, pickaxe, stone-tier, and gold-tier tag entries plus the generated seared melter and fuel tank recipes; SHA-256 `9dd93de8277ddb4ac75df0b064e143f2837318f542c1ccfc03c7278ae63a52db`.
- Manual validation: not performed; a fresh-world client smoke test remains useful for the four seared tank recipes and stone-pickaxe harvesting.
- Tests created or run: baseline `compileJava --rerun-tasks` passed before this change; final tag/resource checks, archive inspection, and `git diff --check` passed; no dedicated gameplay test was added.

## 2026-08-16 - Route ordinary tools through vanilla first-person rendering

**Prompt / Task**
- Make Modern Foundry axes, swords, and other ordinary tools draw and swing with the same vanilla first-person behavior as their vanilla counterparts.

**What Changed**
- Removed `ModifiableItem.initializeClient`, so ordinary Modern Foundry tools and weapons no longer register `ModifiableItemClientExtension`.
- Kept the launcher-specific client extension for custom bow/crossbow draw and charge behavior.
- Preserved the existing native NeoForge re-equip predicate and the separate Modern Foundry tool-data comparison used for block-break reset behavior.

**Steps Taken**
- Read the repository instructions and confirmed `TASK.md` is absent.
- Traced vanilla `ItemInHandRenderer`, `ClientHooks.shouldCauseReequipAnimation`, and NeoForge's `IClientItemExtensions` path.
- Confirmed vanilla axes and swords do not have a special first-person renderer branch; ordinary items use the shared vanilla equip/swing transforms.
- Removed the remaining base-item client extension registration that still left ordinary tools on a custom hand-rendering path.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/java/modernmods/modernfoundry/library/tools/item/ModifiableItem.java`.
- Owning module/system: ordinary tool/weapon client rendering and NeoForge item hand extensions.
- Existing logic reused or extracted: vanilla `ItemInHandRenderer` equip/swing transforms; launcher subclasses retain `ModifiableItemClientExtension` for ranged use.
- Net line change: 8 lines removed from `ModifiableItem.java`; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- Returning `false` from the custom hand extension still leaves ordinary items registered as custom hand-rendered items. Removing that registration lets the vanilla renderer own the entire ordinary equip and swing path, while limiting custom rendering to ranged items that require it.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat clean build --console=plain --no-daemon` passed with 100 existing deprecation warnings.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; SHA-256 `c86e9076331ad16ea723bfbe8497115af3f7da57e8c31f21858ce3bbc3742fc8`.
- Manual validation: skipped at the user's request; compare a Modern Foundry hand axe/sword with vanilla items in the Testing Prism instance.
- Tests created or run: ModernFoundry `test`/`check` passed as part of the build; `git diff --check` passed; no dedicated renderer test was added.

## 2026-08-16 - Restore Tinker station pattern atlas sprites

**Prompt / Task**
- Restore the missing tool-layout and part-slot textures displayed in the Tinker Station and Tinkers Anvil GUIs using the bundled Tinkers Construct 1.20.1 source as reference.

**What Changed**
- Added the existing `gui/tinker_pattern` texture directory to `assets/minecraft/atlases/blocks.json`.
- Kept the existing GUI rendering and all 63 pattern PNG assets unchanged.

**Steps Taken**
- Read the repository instructions; no `TASK.md` exists in the checkout.
- Traced `Pattern.getTexture()`, `GuiUtil.renderPattern`, `TinkerStationScreen.renderIcon`, station layout data, and the reference atlas/provider.
- Confirmed the source PNGs were present while the shipped atlas only listed `fluid/`.
- Preserved unrelated worktree changes and updated the existing main-resource atlas rather than creating a duplicate generated resource.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/resources/assets/minecraft/atlases/blocks.json`.
- Owning module/system: Minecraft block texture atlas used by Tinker Station and Tinkers Anvil pattern rendering.
- Existing logic reused or extracted: current `Pattern`/`GuiUtil.renderPattern` flow and existing `gui/tinker_pattern` assets; no Java rendering changes.
- Net line change: 5 lines added.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The missing art was an atlas-stitching omission, not missing PNG files. Adding the directory source fixes every existing pattern through the shared render path with the smallest scoped change.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat check --console=plain --no-daemon` passed; `verifyGeneratedTextures` and the test task passed.
- Resource validation: the copied `build/resources/main/assets/minecraft/atlases/blocks.json` contains `gui/tinker_pattern/`, and 63 source pattern PNGs were found.
- Full JAR validation: `check build` reached resource processing but the JAR task was blocked by the active Gradle `runServer`/file lock; `jar --rerun-tasks` was likewise blocked by the locked NeoForge client-extra cache file.
- Manual validation: not performed; relaunch a current 1.21.1 client and open both station types to verify the visual result.
- Tests created or run: existing `check`/resource verification; no dedicated test was added.

## 2026-08-16 - Audit 1.20.1 tool parity in the 1.21.1 port

**Prompt / Task**
- Verify that the requested Modern Foundry tools retain the supplied Tinkers Construct 1.20.1 behavior in the NeoForge 1.21.1 port.

**What Changed**
- No Java, generated-resource, registry, or gameplay changes were required.
- Confirmed the 26 requested entries, including the four original staff variants represented by the single Slime Staff category, are registered, exposed in the tools tab, tagged, defined, and modeled.

**Steps Taken**
- Read the repository instructions and confirmed `TASK.md` is absent.
- Compared the 26 current tool-definition JSON files with the supplied 1.20.1 definitions after the expected `modernfoundry`/`tconstruct`, common-tag, and `hilt`/`mantle` namespace migrations; all matched semantically.
- Checked current registration, item tags, tool modules, generated definitions, item models, and the original 1.20.1 registration/provider patterns.
- Ran a dedicated-server bootstrap. Modern Foundry reached mod discovery, event subscription, registry freeze, and common setup, then Hilt 1.13 failed during command registration before world load because `DumpLootModifiers` passed a `ResourceLocation` to `Component.translatable`.
- Ran a client bootstrap through resource reload; no Modern Foundry errors or tool-model load failures were reported.

**Architecture / Module Ownership**
- Relevant class/module change: none; this was a parity audit of `TinkerTools`, `ToolDefinitionDataProvider`, `ItemTagProvider`, tool item classes, generated tool definitions, and models.
- Owning module/system: existing Modern Foundry tool-definition, item, modifier, mining, weapon, projectile, shield, and client-resource systems.
- Existing logic reused or extracted: existing 1.21.1 port and the supplied 1.20.1 definitions; no parallel implementation added.
- Net line change: documentation only; no source or generated gameplay lines changed.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The requested behavior is already present in the port, so speculative rewrites would increase risk without changing the verified result.
- The dedicated-server limitation belongs to the external Hilt 1.13 dependency and prevents a fresh-world server smoke test; it is not a Modern Foundry tool-definition failure.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat check --console=plain --no-daemon` passed; forced `gradlew.bat jar --rerun-tasks --console=plain --no-daemon` passed.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; all 26 requested tool-definition entries and 26 corresponding item-model entries are present; SHA-256 `C97201A1C646EBFD4A1814190CF3A509DDF2D315C46CA30FDBE88ACF6F5BA526`.
- Manual validation: client startup/resource reload completed; in-world use of mining AOE, vein mining, tree felling, crop harvesting, combat, ranged, projectile, melting, and shield behavior remains unperformed. Dedicated-server world load is blocked by the Hilt exception above.
- Tests created or run: existing JUnit/check suite passed; generated-texture verification passed; `git diff --check` passed; no new test was added because no implementation changed.

## 2026-08-16 - Restore NeoForge area-of-effect block breaking

**Prompt / Task**
- Restore 1:1 block-breaking behavior from the supplied Tinkers Construct 1.20.1 source after a sledge hammer displayed a 3x3 preview but broke only the center block in Modern Foundry 1.21.1.

**What Changed**
- Replaced the missing NeoForge item-hook invocation with a `PlayerInteractEvent.LeftClickBlock` server handler at the end of the interaction event chain.
- Routed the event's actual hit face through `ToolHarvestLogic` into the existing AOE iterator and harvest logic.
- Preserved the original stacked `ModifiableItem` behavior and left existing Hilt, tool definitions, and generated AOE data unchanged.

**Steps Taken**
- Read the repository instructions; `TASK.md` is absent in this checkout.
- Compared `ModifiableItem`, `ModifiableLauncherItem`, `ToolHarvestLogic`, `BoxAOEIterator`, and `BlockSideHitListener` with `TinkersConstruct-1.20.1`.
- Verified NeoForge 21.1's `IItemExtension` does not expose the old `onBlockStartBreak` hook and provides `LeftClickBlock` as the replacement event.
- Preserved the existing dirty worktree changes and limited source edits to the block-break path.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/java/modernmods/modernfoundry/tools/logic/ToolEvents.java` and `src/main/java/modernmods/modernfoundry/library/tools/helper/ToolHarvestLogic.java`.
- Owning module/system: Modern Foundry's NeoForge tool interaction and shared server harvest/AOE logic.
- Existing logic reused or extracted: existing `handleBlockBreak`, `runBlockBreak`, `BoxAOEIterator`, `BlockSideHitListener`, and data-driven sledge definition; no Hilt code changed.
- Net line change: 42 source lines net (45 added, 3 removed); no source files added.
- Build files updated: none.

**Rationale / Tradeoffs**
- The port retained the 1.20.1 method but NeoForge 21.1 removed the Forge item-level hook, leaving the AOE implementation unreachable for normal block clicks. The event bridge is the smallest runtime translation required.
- The handler runs at `LOWEST` so existing left-click interactions can cancel first, and it uses the event face rather than relying on stale server-side face state.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat build --console=plain --no-daemon` passed; clean-build attempts were separately blocked by Gradle cleanup/generated Lombok-config races.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; archive contains `ToolEvents.class`, `ToolHarvestLogic.class`, and the sledge definition; SHA-256 `31F5179218261D294B67926F730877E5EBA9132CD0BF67E4105CA48C053C2F14`.
- Manual validation: `runClient` reached NeoForge/Minecraft initialization but crashed before a world loaded because `assets/modernfoundry/book/encyclopedia/fr_fr/armor/info.json` is missing from the existing runtime resource tree; no in-world AOE smoke test was possible.
- Tests created or run: targeted `ToolHarvestLogicTest` passed; full `test`/`check` passed through `build`; `verifyGeneratedTextures` and `git diff --check` passed; no new test was added because the server event requires a live game interaction.

## 2026-08-16 - Restore stack-sensitive tool attack attributes

**Prompt / Task**
- Investigate Modern Foundry axes, swords, and hammers being equipped and swung like ordinary items, determine whether the fault belongs to Modern Foundry or Hilt, and restore vanilla-style behavior.

**What Changed**
- Added NeoForge's `getDefaultAttributeModifiers(ItemStack)` implementation to `ModifiableItem` and `ModifiableLauncherItem`.
- Converted the existing `AttributesModifierHook` results into NeoForge `ItemAttributeModifiers` for main-hand and off-hand use, preserving the existing data-driven tool stats and modifier hooks.
- Kept ordinary `ModifiableItem` stacks on Minecraft's vanilla first-person equip/swing renderer; launcher subclasses retain their custom ranged-use transforms.
- Updated the README to document the resulting vanilla-style behavior.

**Steps Taken**
- Read the repository instructions and confirmed `TASK.md` is absent.
- Compared Minecraft 1.21.1 `ItemInHandRenderer`, player attack-strength timing, vanilla sword/digger attributes, and the supplied Tinkers Construct 1.20.1 item/client-extension code.
- Inspected NeoForge 21.1's `IItemExtension` and `IItemStackExtension` to confirm the stack-sensitive attribute hook is the runtime path used when a stack has no explicit attribute component.
- Preserved unrelated dirty worktree changes and did not launch Prism or a live client.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/java/modernmods/modernfoundry/library/tools/item/ModifiableItem.java`, `src/main/java/modernmods/modernfoundry/library/tools/item/ranged/ModifiableLauncherItem.java`, and `README.md`.
- Owning module/system: Modern Foundry's shared item attribute bridge and Minecraft's vanilla first-person renderer.
- Existing logic reused or extracted: `AttributesModifierHook.getHeldAttributeModifiers(...)`, `ToolStack`, existing tool stats/modifier data, and NeoForge's `ItemAttributeModifiers` component API; no Hilt code changed.
- Net line change: 27 additions and 20 deletions across the three task files.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Minecraft's equip interpolation and attack cooldown are driven by the player's effective `ATTACK_SPEED`; vanilla does not select a separate axe or sword first-person branch for ordinary swings.
- The port retained the old Forge-era `getAttributeModifiers(EquipmentSlot, ItemStack)` calculation but did not expose it through NeoForge 1.21.1's stack-sensitive item hook, so Hilt never received the missing tool attributes. The fix bridges the existing calculation instead of duplicating it or changing Hilt.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat clean build --console=plain --no-daemon` passed.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; SHA-256 `31f5179218261d294b67926f730877e5eba9132cd0bf67e4105ca48c053c2f14`.
- Bytecode/archive checks: `javap` confirmed the stack-sensitive method in both item bases; the archive contains both compiled classes and `META-INF/neoforge.mods.toml`.
- Manual validation: not performed; the user will perform the Prism client smoke test comparing vanilla and Modern Foundry equip/swing behavior.
- Tests created or run: existing `test` task passed through the full build; no new test was added because the remaining confirmation is client-visible timing/animation behavior.

## 2026-08-16 - Build latest ModernFoundry 4.0.1 JAR

**Prompt / Task**
- Build the latest Modern Foundry JAR.

**What Changed**
- Rebuilt the current 1.21.1-4.0.1 artifact with the existing Gradle workflow.
- No source, Gradle, or player-facing resource files were changed by this build task.

**Steps Taken**
- Confirmed `TASK.md` is absent and inspected the current branch, version, dependency JAR, and existing artifact.
- Ran `rtk proxy cmd.exe /d /c ".\\gradlew.bat build --rerun-tasks --console=plain --no-daemon"`.
- Inspected the fresh artifact timestamp, checksum, archive entries, and embedded NeoForge descriptor.

**Architecture / Module Ownership**
- Relevant class/module change: Gradle `build` output under `build/libs`.
- Owning module/system: Modern Foundry's existing NeoForge Gradle build.
- Existing logic reused or extracted: existing `build`, `test`, `check`, `verifyGeneratedTextures`, and `jar` tasks.
- Net line change: none from the build; only this required log entry was appended.
- New files: no tracked files; build outputs remain ignored.
- Build files updated: none.

**Rationale / Tradeoffs**
- `--rerun-tasks` was used so the reported JAR is freshly produced rather than an older up-to-date artifact.

**Build / Validation**
- Production build or compile-only check: `build` passed in 4m 13s; `compileJava`, `test`, `check`, and `jar` completed. The compiler reported 100 existing deprecation/unchecked warnings.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.0.1-NeoForge.jar`; SHA-256 `40ea7a4189f8b3d2624667820c6caef7748386f468808dbc2e49c76acb44e1be`.
- Archive checks: `META-INF/neoforge.mods.toml`, `pack.mcmeta`, and `modernmods/modernfoundry/TConstruct.class` are present; the descriptor reports `modernfoundry` 4.0.1 and required Hilt 1.13.
- Manual validation: not performed; client, dedicated-server, fresh-world, multiplayer, and optional-integration behavior remain outside this build check.
- Tests created or run: existing `test`, `check`, `verifyGeneratedTextures`, and `git diff --check` passed; no new test was added.

## 2026-08-16 - Document repository directory policy

**Prompt / Task**
- Add a Modern Foundry-specific directory policy to the top of `AGENTS.md`.

**What Changed**
- Added the repository tree, allowed edit locations, and forbidden read-only/generated locations to `AGENTS.md`.
- Recorded the documentation change in `CHANGELOG.md`.

**Steps Taken**
- Read the root `TASK.md`, which is currently empty.
- Reviewed the existing top-level directories, `.gitignore`, tracked paths, and current worktree changes before editing.

**Architecture / Module Ownership**
- Relevant class/module change: repository instruction documentation in `AGENTS.md`.
- Owning module/system: Modern Foundry repository workflow and source-tree boundaries.
- Existing logic reused or extracted: existing root layout and `.gitignore` directory classifications.
- Net line change: documentation only; no Java, resource, or build logic changed.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The policy identifies `src/**` as the implementation tree while protecting reference, dependency, generated, runtime, and packaged-artifact directories from accidental edits.

**Build / Validation**
- Production build or compile-only check: not run; this was a documentation-only change.
- Manual validation: reviewed the complete diff and confirmed the existing unrelated worktree changes remained untouched.
- Tests created or run: `git diff --check`.

## 2026-08-16 - Restore shader-compatible fluid rendering

**Prompt / Task**
- Fix Modern Foundry liquids becoming invisible when shader packs are enabled while retaining the working fluid behavior from the Tinkers Construct reference.

**What Changed**
- Changed Modern Foundry's shared fluid render type from Hilt's custom fog-fix shader to Minecraft's `POSITION_COLOR_TEX_LIGHTMAP_SHADER`.
- Routed smeltery tanks, gauges, faucets, channels, casting/proxy tanks, and fluid projectiles through the shared type.
- Added a buffer adapter for Hilt's scaled-fluid helper so its internal hard-coded Hilt fluid type is remapped to the Modern Foundry type.
- Documented the shader-compatible fluid path in `README.md` and `CHANGELOG.md`.

**Steps Taken**
- Read the root `TASK.md`, which is currently empty.
- Compared Modern Foundry's fluid render calls and render types against `TinkersConstruct-1.20.1`.
- Traced Hilt's `HiltRenderTypes.FLUID` and `HiltShaders` implementation; Hilt documents that its custom fluid fog-fix shader can break shader compatibility and exposes the vanilla shader as its fallback.
- Preserved unrelated dirty worktree changes and did not change the Hilt dependency source or JAR.

**Architecture / Module Ownership**
- Relevant class/module change: `library/client/TinkerRenderTypes.java`, `library/client/RenderUtils.java`, smeltery client renderers, and `tools/client/FluidEffectProjectileRenderer.java`.
- Owning module/system: Modern Foundry client-side fluid and block-entity rendering.
- Existing logic reused or extracted: Hilt's `FluidRenderer` geometry and fluid texture/light calculations; only the render type and Hilt buffer selection were changed.
- Net line change: 21 additions and 15 deletions across the eight task source files, excluding documentation and pre-existing unrelated worktree edits.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The custom Hilt fluid shader is the shader-specific compatibility boundary. Using Minecraft's existing position/color/texture/lightmap shader keeps the established translucent, no-cull fluid geometry while allowing shader packs to handle the draw through a vanilla shader path.
- The Hilt dependency remains unchanged; the adapter is limited to Hilt's `FLUID` render type and preserves all other buffer requests.

**Build / Validation**
- Production build or compile-only check: `gradlew.bat build --console=plain --no-daemon` passed in 5m 12s; the compiler reported 20 existing deprecation warnings.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.1.0-NeoForge.jar`; SHA-256 `F81343EB09FBD887173A5B7519C0F94EC8B72290D45B620B8F1EDDE41E729AE5`.
- Manual validation: not performed; an in-world client smoke test with the affected shader pack is still required for tanks, casting fluids, world fluids, and projectile effects.
- Tests created or run: `compileJava`, `build`, and `git diff --check`; no new test was added because this is a client render-state integration change.

## 2026-08-16 - Complete 1.20.1 tool and tool-part parity data

**Prompt / Task**
- Make Modern Foundry's 1.21.1 weapons, tools, materials, and tool parts mirror the supplied Tinkers Construct 1.20.1 values, speeds, effects, and supporting data.

**What Changed**
- Added Jadeite to the material registry/data providers, composite recipe, Nether-gated material tag, render metadata, and generated material resources.
- Restored missing ribcage repair stats and material traits: Blazing Bone conductive, End Rod ammo hover, and End Rod ribcage float.
- Added the missing `float` modifier and `ModifierIds.floaty` provider entry.
- Changed armor luck and fortune targeting to the worn-armor tag so the modifier applies to equipped armor rather than every armor stack.
- Restored the reference shell support in the unknown material sprite provider and the reference fiery render fallbacks.
- Preserved the existing NeoForge AOE harvest bridge and stack-sensitive tool attribute path; no Hilt source change was required.

**Steps Taken**
- Read the root `TASK.md`, which is currently empty.
- Compared the Modern Foundry generated tool/material/modifier resources with `References/TinkersConstruct-1.20.1`, normalizing only the known Modern Foundry/Hilt namespace and 1.21.1 NeoForge/common-tag/attribute API translations.
- Verified parity counts and zero normalized mismatches for 45 tool definitions, 98 material definitions, 93 material-stat files, 93 trait files, 292 modifiers, and 94 material-render files.
- Ran `runData`; it completed successfully, but this checkout registered zero active data providers and wrote no generated provider output, so the committed generated resources were synchronized manually from the read-only reference and reviewed.
- Preserved unrelated dirty documentation, render, and configuration changes in the worktree.

**Architecture / Module Ownership**
- Relevant class/module change: material and modifier data providers under `tools/data/material`, `tools/data/sprite`, and `tools/data/ModifierProvider`, plus synchronized generated JSON and required ribcage/repair-kit textures.
- Owning module/system: Modern Foundry's data-driven material, modifier, tool-part, and tool-definition systems.
- Existing logic reused or extracted: existing material IDs, stat types, trait builders, modifier builders, generated-resource layout, and the existing AOE/harvest/attribute runtime paths.
- Net line change: parity data/provider corrections only; no new runtime abstraction or Hilt change.
- New files: Jadeite data/recipe/render resources, `float.json`, and the generated ribcage/repair-kit textures listed by the worktree diff.
- Build files updated: none.

**Rationale / Tradeoffs**
- Kept the port's current `modernfoundry`, Hilt, NeoForge, and common-tag identifiers while comparing semantics against the old Forge/Tinkers Construct identifiers; this preserves 1.21.1 compatibility without copying obsolete API names.
- Corrected the source providers as well as generated output. Because no active data providers are registered in this checkout, generated resources were updated from the read-only reference only after the provider/source diff was reviewed.
- Hilt was not modified: the parity gaps were in Modern Foundry's material/modifier data and NeoForge-facing runtime translation already owned by Modern Foundry.

**Build / Validation**
- Production build: `rtk cmd /d /c ".\\gradlew.bat clean build --console=plain --no-daemon"` passed in 4m 55s; the follow-up `build` after the provider corrections passed in 3m 06s. Existing compiler deprecation/unchecked warnings remained.
- Data task: `runData --console=plain --no-daemon` passed in 34s and reported `All providers took: 0 ms` with zero generated providers.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.1.0-NeoForge.jar`; SHA-256 `f4112ca95ae790deed89b9d9be5829c413e8cc919f349ce6fd5591e43b7ad00a`.
- Tests/checks: existing `test`/`check`, `verifyGeneratedTextures`, parsing of all 9,894 generated JSON files, normalized reference parity audit, and `git diff --check` passed.
- Manual validation: not performed. A fresh-world client and dedicated-server smoke matrix is still required for mining speed, AOE/vein/tree/crop behavior, melee/severing, projectiles, melting, hybrid tools, and both shields.

## 2026-08-16 - Preserve anvil material textures across reloads

**Prompt / Task**
- Preserve a manyullyn/material texture on a Modern Foundry Anvil after a client restart.

**What Changed**
- Migrated `RetexturedTableBlockEntity` texture persistence to provider-aware `saveSynced` and `loadAdditional` hooks.
- Migrated `TinkerStationBlockEntity` material persistence to the same active hooks, covering Tinkers and Scorched Anvils.
- Kept the existing `texture` and `Material` NBT keys and dynamic model path unchanged.

**Steps Taken**
- Read the root `TASK.md`, which is currently empty.
- Traced anvil placement through `TinkerStationBlock` and the shared retextured table block entity.
- Verified the Hilt 1.13 save/load bridge and NeoForge 1.21.1 block-entity persistence signatures before changing the overrides.
- Preserved unrelated generated, documentation, and configuration state in the worktree.

**Architecture / Module Ownership**
- Relevant class/module change: `tables/block/entity/table/RetexturedTableBlockEntity.java` and `TinkerStationBlockEntity.java`.
- Owning module/system: Modern Foundry retextured table block entities and dynamic anvil model data.
- Existing logic reused or extracted: existing texture/material serialization, `RetexturedHelper`, and `ModelProperties` model-data flow.
- Net line change: 2 source lines net; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- NeoForge 1.21.1 loads world block entities through `loadAdditional` and saves them through provider-aware `saveAdditional`; Hilt delegates its synchronized data through the matching provider-aware `saveSynced` hook. The old no-provider overrides were not part of the disk path.
- Fixed the shared persistence boundary so all retextured tables benefit, while leaving IDs, resource models, and gameplay behavior unchanged.

**Build / Validation**
- Production compile: `rtk proxy .\\gradlew.bat compileJava --console=plain --no-daemon` passed; existing deprecation warnings remained.
- Production build: `rtk proxy .\\gradlew.bat build --console=plain --no-daemon` passed in 3m 45s, including `test`, `check`, and `verifyGeneratedTextures`.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.1.1-NeoForge.jar`; SHA-256 `002a0b5c486bb9505257827c9a1c0cdecfb8589d404d7ee3b067f28534aa6972`.
- Tests/checks: `git diff --check` passed; `testJunit` reported `NO-SOURCE`.
- Manual validation: not performed. A client smoke test placing a manyullyn anvil, restarting the client/world, and checking both anvil variants remains required.

## 2026-08-16 - Write anvil textures through the chunk-save path

**Prompt / Task**
- Fix anvils still reverting to the stock appearance after relogging; Jade also showed the original untextured anvil.

**What Changed**
- Added provider-aware `saveAdditional` overrides to `RetexturedTableBlockEntity` and `TinkerStationBlockEntity`.
- Persisted the existing `texture` and `Material` keys directly through the inventory block-entity disk-save path.
- Retained `saveSynced` for update tags and `loadAdditional` for world/client loading.

**Steps Taken**
- Used the supplied screenshot as runtime evidence: the Jade pick-stack icon confirmed the block entity had fallen back to the default texture state.
- Inspected Hilt 1.13 bytecode and found `InventoryBlockEntity.saveAdditional` writes inventory through `NameableBlockEntity` without delegating to Hilt's `saveSynced` bridge.
- Added the missing disk-save hooks, rebuilt the project, and reviewed the complete diff.

**Architecture / Module Ownership**
- Relevant class/module change: `tables/block/entity/table/RetexturedTableBlockEntity.java` and `TinkerStationBlockEntity.java`.
- Owning module/system: Modern Foundry retextured table block-entity persistence and dynamic anvil model data.
- Existing logic reused or extracted: existing NBT keys, `RetexturedHelper`, `ModelProperties`, and provider-aware load/update hooks.
- Net line change: 16 additional source lines; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- The previous fix corrected the provider-aware sync/load signatures but did not cover the actual world-save override inherited from `InventoryBlockEntity`. Explicit `saveAdditional` serialization closes that gap without changing IDs, models, or gameplay behavior.

**Build / Validation**
- Production compile: `rtk proxy .\\gradlew.bat compileJava --console=plain --no-daemon` passed; existing deprecation warnings remained.
- Production build: `rtk proxy .\\gradlew.bat build --console=plain --no-daemon` passed in 51s, including `test`, `check`, and `verifyGeneratedTextures`.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.1.1-NeoForge.jar`; SHA-256 `1e6ff9e9837e3058b51c71167cf1b88ed68aa58c311ac537e5911bafb64564c3`.
- Tests/checks: `git diff --check` passed; `testJunit` reported `NO-SOURCE`.
- Manual validation: not performed. The rebuilt JAR still requires the in-game manyullyn-anvil placement/relog/Jade smoke test.

## 2026-08-16 - Refresh anvil model data after reload

**Prompt / Task**
- Fix manyullyn/material anvils that render as the stock white anvil after relogging and only regain their color after a nearby block is broken.

**What Changed**
- Replaced the ineffective `getModelData()` comparison in `RetexturedTableBlockEntity.textureUpdated()` with Hilt's existing `RetexturedHelper.onTextureUpdated(this)` refresh path.
- Reloaded retextured tables now request fresh model data and send the normal block update, invalidating the client renderer cache immediately.
- Kept the existing NBT keys, material/texture selection, block IDs, and model resources unchanged.

**Steps Taken**
- Used the nearby-block-break behavior to identify stale client model data rather than missing material persistence.
- Traced the shared retextured-table update path and reused the existing Hilt helper instead of adding a second renderer refresh mechanism.
- Rebuilt the project and reviewed the complete worktree diff.

**Architecture / Module Ownership**
- Relevant class/module change: `tables/block/entity/table/RetexturedTableBlockEntity.java`.
- Owning module/system: Modern Foundry retextured table block entities and dynamic anvil model data.
- Existing logic reused or extracted: Hilt `RetexturedHelper`, `ModelProperties` model-data flow, and the provider-aware persistence hooks from the preceding fix.
- Net line change: replaced the dead comparison with one shared helper call; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- The old comparison inspected model data after `texture` had already been changed, so it could compare equal and skip `requestModelDataUpdate()`. A neighboring block break then forced the rebuild, which exactly matched the reported behavior.
- The shared helper is the smallest fix that covers every retextured table using this path without changing gameplay or save data.

**Build / Validation**
- Production build: `rtk proxy cmd.exe /d /c ".\\gradlew.bat build --console=plain --no-daemon"` passed in 55s, including `test`, `check`, and `verifyGeneratedTextures`.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.1.1-NeoForge.jar`; SHA-256 `35be57576b3741ac096f6eb2f952359145c81cce5ec5289d7a1dfe462d6224ae`.
- Tests/checks: `testJunit` reported `NO-SOURCE`; `git diff --check` passed.
- Manual validation: not performed. The new JAR still requires a fresh manyullyn-anvil placement, relog/client restart, Jade tooltip, and nearby-block-break smoke test.

## 2026-08-16 - Translate floating island worldgen templates

**Prompt / Task**
- Ensure the original Tinkers Construct 1.20.1 worldgen, including floating slime islands, is properly translated to Modern Foundry on Minecraft 1.21.1.

**What Changed**
- Rewrote legacy `tconstruct:` namespace IDs in all 25 shipped island structure NBT templates.
- Covered the dirt, sky, earth, blood, and End template families across all five island sizes.
- Left the read-only reference and unrelated book structure NBT untouched.

**Steps Taken**
- Compared the current worldgen Java and generated JSON inventory with `References/TinkersConstruct-1.20.1/`.
- Confirmed the six island structures, four structure sets, biome tags, placement logic, tree features, and spawn settings were already present.
- Found legacy namespace IDs in compressed NBT palettes/data markers, translated them to `modernfoundry`, and verified the built JAR contents.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/resources/data/modernfoundry/structures/islands/` and `src/generated/resources/data/modernfoundry/structures/islands/`.
- Owning module/system: Modern Foundry island structure templates consumed by `IslandPiece` and `IslandStructure`.
- Existing logic reused or extracted: existing 1.21.1 structure registration, placement, data-marker handling, and repalletter mappings.
- Net line change: 0 text lines; 25 compressed NBT resources updated.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Registration and placement parity was already complete; the remaining defect was resource-level namespace translation. The stale IDs prevented current `modernfoundry` palettes and `IslandPiece` data markers from resolving.
- Kept the fix data-only and scoped to worldgen, avoiding unrelated legacy book structures.

**Build / Validation**
- Production build: `rtk proxy cmd.exe /d /c ".\\gradlew.bat clean build --console=plain --no-daemon"` passed in 5m 53s.
- Static validation: all 25 NBT files decoded with no `tconstruct:`/`slimeknights:` IDs; all 31 worldgen JSON files parsed; six structures and four structure sets were present; `git diff --check` passed.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.2-NeoForge.jar`; SHA-256 `541bdc40e9fedfd6199e7f9a5780b8b43f2cbec9e3ef13a7aa6c4de373e796d6`.
- JAR validation: all 25 translated island templates were present and readable in the artifact.
- Manual validation: not performed. A fresh-world client and dedicated-server smoke test remains required to confirm visible island placement, collision, trees, foliage, fluids, and mob spawns.

## 2026-08-16 - Repair translated island NBT string lengths

**Prompt / Task**
- Investigate why `/place template` failed and `/place structure modernfoundry:sky_slime_island` reported success without showing a floating island.

**What Changed**
- Corrected the two-byte NBT string-length fields for every translated `modernfoundry:` namespace value across all 25 island templates.
- Repaired 2,500 namespace fields in the generated sky, earth, blood, End, and main-resource dirt templates.
- No Java, registry, structure JSON, or generation-placement logic changed.

**Steps Taken**
- Compared the launch log command results with the 1.21.1 `StructureTemplate.placeInWorld` return paths.
- Decompressed a failing template and found values such as `modernfoundry:earth_slime_dirt` still carrying the shorter legacy `tconstruct:` length.
- Repaired the length fields, decoded all 25 source NBT files, and verified their palettes, block lists, dimensions, and namespace contents.
- Rebuilt the production JAR and decoded all 25 templates from inside the artifact.

**Architecture / Module Ownership**
- Relevant class/module change: `src/main/resources/data/modernfoundry/structures/islands/` and `src/generated/resources/data/modernfoundry/structures/islands/`.
- Owning module/system: Modern Foundry island structure templates consumed by `IslandPiece` and `StructureTemplate`.
- Existing logic reused or extracted: existing island structure registration and vanilla compressed-NBT template loading.
- Net line change: 0 text lines; 25 compressed NBT resources repaired.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The namespace byte replacement was incomplete at the NBT encoding layer: the three-byte namespace expansion shifted each value past its stored length, leaving Minecraft with invalid template data. Updating those fields fixes the load failure at the resource boundary without changing worldgen behavior.

**Build / Validation**
- Production build: `rtk proxy cmd.exe /d /c ".\\gradlew.bat clean build --console=plain --no-daemon"` passed in 5m 12s; existing deprecation warnings remain.
- Static validation: all 25 source NBT files and all 25 JAR NBT entries decoded fully; no `tconstruct:` bytes remained; `git diff --check` passed.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.2-NeoForge.jar`; SHA-256 `22da5dc299b88c1dd4f4809c69136d6bb7c4d7cb1b8d4c9cf3a310fcbaa09331`.
- Manual validation: not performed. The existing Slime Test world must be restarted with this rebuilt JAR, and a fresh chunk or direct `/place template` test is still required; prior failed generation cannot retroactively create blocks.

## 2026-08-16 - Fix 1.21.1 island template resource paths

**Prompt / Task**
- Investigate the exact `/place template` failure after the island NBT namespace and string-length repairs.

**What Changed**
- Moved all 25 island NBT templates from `data/modernfoundry/structures/islands/` to `data/modernfoundry/structure/islands/`.
- Kept the repaired NBT contents unchanged; this corrects only the resource directory consumed by Minecraft 1.21.1.

**Steps Taken**
- Used the in-game result `There is no template with id "modernfoundry:islands/sky/11x1x11"` to trace the failure to resource discovery.
- Verified Minecraft 1.21.1 uses `FileToIdConverter("structure", ".nbt")`, while the JAR exposed the files under the plural `structures` directory.
- Renamed the generated sky, earth, blood, End, and main-resource dirt template paths and rebuilt the production artifact.
- Synced the rebuilt artifact to the local Prism Testing instance.

**Architecture / Module Ownership**
- Relevant class/module change: `src/generated/resources/data/modernfoundry/structure/islands/` and `src/main/resources/data/modernfoundry/structure/islands/`.
- Owning module/system: vanilla `StructureTemplateManager` resource loading used by `IslandPiece` and direct `/place template` commands.
- Existing logic reused or extracted: existing island registration and template IDs; no Java or worldgen JSON changes.
- Net line change: required-log documentation updates; 25 binary resource renames.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Minecraft 1.21.1 resolves structure templates from the singular `structure` directory. The previous plural path let the resources appear in the JAR while remaining invisible to `StructureTemplateManager`.
- A resource-path correction is sufficient; adding a custom loader or command would duplicate vanilla behavior.

**Build / Validation**
- Production build: `rtk proxy cmd.exe /d /c ".\\gradlew.bat clean build --console=plain --no-daemon"` passed in 6m 19s.
- Static validation: the JAR contains all 25 templates under `data/modernfoundry/structure/islands/`, including `sky/11x1x11.nbt`; no old plural island path is present.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.2-NeoForge.jar`; SHA-256 `f83ad1f29da6bdca868d8de8b435ffbb5a72939435d1e7e08fc053b204459346`.
- Tests/checks: `testJunit` reported `NO-SOURCE`; `check`, `verifyGeneratedTextures`, and `git diff --check` passed.
- Manual validation: the fixed JAR is synced, but the currently running client must be restarted before the direct `/place template` smoke test.

## 2026-08-16 - Correct custom slime hitboxes

**Prompt / Task**
- Fix Enderslime, Skyslime, and Terracube hitboxes that were substantially larger than their rendered entities.

**What Changed**
- Changed the registered base dimensions for all three custom slime entity types from `2.04F` to `0.52F`.
- Left the slime renderers, entity subclasses, IDs, and size/splitting behavior unchanged.

**Steps Taken**
- Read the empty root `TASK.md`.
- Traced the three entity registrations and the shared vanilla `Slime` dimension path.
- Confirmed Minecraft 1.21.1's vanilla slime registration uses `0.52F` base dimensions while the current port retained the pre-1.21 `2.04F` value.
- Reviewed the focused source diff and checked that all three registrations now use `0.52F`.

**Architecture / Module Ownership**
- Relevant class/module change: `world/TinkerWorld.java` entity registrations.
- Owning module/system: Modern Foundry custom slime entity types and vanilla slime dimensions.
- Existing logic reused or extracted: vanilla 1.21.1 `Slime` dimension scaling; no new helper or abstraction.
- Net line change: 3 source lines; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- The old `2.04F` value is the legacy maximum slime base size. In 1.21.1, slime dimensions are scaled from a `0.52F` base, so retaining `2.04F` inflated size-1 collision boxes by roughly four times.
- Kept the fix at the registration boundary so combat, movement, spawning, rendering, and slime splitting retain their existing behavior.

**Build / Validation**
- Production build: `rtk proxy cmd.exe /d /c ".\\gradlew.bat build --console=plain --no-daemon"` passed after retrying a transient `:test` cleanup failure caused by a locked generated `build/test-results/test/binary/output.bin`; existing deprecation warnings remain.
- Tests/checks: `:test` completed as `UP-TO-DATE` after retry, `check` passed, and `testJunit` reported `NO-SOURCE`.
- Static validation: `git diff --check` passed; all three registrations were confirmed at `0.52F`.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.2-NeoForge.jar`; SHA-256 `2cde569c2c8b81036491c71cc0eb4a552f5f2009a301c1a923906af1a59b2bdb`.
- Manual validation: not performed. An in-game F3+B smoke test with freshly spawned custom slimes remains required.

## 2026-08-17 - Allow vanilla glass in early smeltery recipes

**Prompt / Task**
- Fix recipes such as fuel gauges and tanks requiring Modern Foundry clear glass before a smeltery or melter can be made.

**What Changed**
- Added `minecraft:glass` to the shipped `c:glass/colorless` block and item tags.
- Added `minecraft:glass_pane` to the shipped `c:glass_panes/colorless` block and item tags.
- Kept the existing fuel gauge, fuel tank, and other recipe definitions unchanged.

**Steps Taken**
- Read the empty root `TASK.md` and confirmed the active `Neo/1.21.1` branch.
- Traced the generated fuel gauge and fuel tank recipes to `c:glass`, then traced that tag through its colorless subtag.
- Checked `build.gradle`; the canonical singular generated tag resources are shipped while the legacy data providers are excluded from the main source set.
- Reviewed the focused diff and verified the resulting archive contents.

**Architecture / Module Ownership**
- Relevant resource change: `src/generated/resources/data/c/tags/{block,item}/glass{,_panes}/colorless.json`.
- Owning module/system: shipped NeoForge common block and item tags used by crafting recipes.
- Existing logic reused or extracted: existing `c:glass` and `c:glass_panes/colorless` recipe tags; no new helper or abstraction.
- Net line change: four vanilla tag entries across four existing files; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- Broadened the common colorless tags at their source so every existing recipe using the common tags accepts vanilla glass, while retaining Modern Foundry clear glass as a valid alternative.
- No recipe-specific exceptions or balance changes were added.

**Build / Validation**
- Production build: `rtk .\\gradlew.bat clean build --console=plain --no-daemon` passed; existing deprecation warnings remain.
- Tests/checks: Gradle `:test` and `:check` passed; `:testJunit` reported `NO-SOURCE`.
- Static validation: `git diff --check` passed; the exact JAR archive contains all four corrected tag files and all four seared/scorched fuel gauge/tank recipes.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.3-NeoForge.jar`; SHA-256 `4ea4eef92250eeeaa356d9386ba877568a119a8da40309e13b9fb05adf02e459`.
- Manual validation: not performed. A fresh-world client smoke test remains useful for recipe UI and runtime tag resolution.

## 2026-08-17 - Build ModernFoundry 4.1.4 JAR

**Prompt / Task**
- Build the latest Modern Foundry JAR.

**What Changed**
- Produced the versioned 4.1.4 NeoForge JAR from the clean checkout.
- No source or shipped resource changes were made.

**Steps Taken**
- Read the empty root `TASK.md` and confirmed the active `Neo/1.21.1` branch.
- Checked `gradle.properties`, the local Hilt 1.13 dependency, and the clean worktree.
- Ran `rtk .\\gradlew.bat clean build --console=plain --no-daemon`.
- Inspected the exact primary JAR and confirmed its required descriptor, metadata, repaired glass tag, and fuel-tank recipe entries.

**Architecture / Module Ownership**
- Relevant artifact: `build/libs/ModernFoundry-1.21.1-4.1.4-NeoForge.jar`.
- Owning module/system: Gradle production build and NeoForge JAR packaging.
- Existing logic reused or extracted: existing Gradle wrapper, resource processing, tests, and packaging tasks.
- Net line change: zero source/resource lines; build output is generated and ignored.
- New files: none in the repository.
- Build files updated: none.

**Rationale / Tradeoffs**
- Used the clean build path to ensure the reported JAR was regenerated from the current version instead of relying on a stale artifact.

**Build / Validation**
- Production build: `rtk .\\gradlew.bat clean build --console=plain --no-daemon` passed in 7m49s; existing deprecation warnings remain.
- Tests/checks: Gradle `:test` and `:check` passed; `:testJunit` reported `NO-SOURCE`.
- Archive validation: `META-INF/neoforge.mods.toml`, `pack.mcmeta`, `data/c/tags/item/glass/colorless.json`, and the seared fuel-tank recipe are present.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.4-NeoForge.jar`; SHA-256 `238b86893f814f95341f1fff10bc3bab8c704633f1f17dddb387688f35768ada`.
- Manual validation: not performed; client, dedicated-server, and fresh-world smoke tests remain outstanding.

## 2026-08-17 - Make cobalt ore harvestable with diamond-tier tools

**Prompt / Task**
- Make Nether cobalt ore drop its ore output when mined with a diamond pickaxe; diamond+ includes netherite.

**What Changed**
- Added `modernfoundry:cobalt_ore` to `minecraft:mineable/pickaxe`.
- Added `modernfoundry:cobalt_ore` to `minecraft:needs_diamond_tool`, so diamond and netherite tools qualify.
- Updated the dormant `BlockTagProvider` to preserve the diamond-tier harvest requirement during future data generation.

**Steps Taken**
- Read the empty root `TASK.md` and confirmed the active `Neo/1.21.1` branch.
- Traced `TinkerWorld.cobaltOre`, its `requiresCorrectToolForDrops()` property, the shipped vanilla harvest tags, and the existing cobalt ore loot table.
- Found that the shipped pickaxe tag contained only the seared melter and fuel tank, while cobalt ore was absent from a vanilla harvest-tier tag.
- Updated the canonical generated resources and the dormant provider without changing the existing loot table.

**Architecture / Module Ownership**
- Relevant source/resource changes: `common/data/tags/BlockTagProvider.java` and `data/minecraft/tags/block/{mineable/pickaxe,needs_diamond_tool}.json`.
- Owning module/system: vanilla Minecraft block harvest tags and Modern Foundry cobalt ore loot data.
- Existing logic reused or extracted: `requiresCorrectToolForDrops()`, vanilla diamond-tier tag semantics, and the existing `blocks/cobalt_ore` loot table.
- Net line change: 9 additions and 2 removals across the source and shipped tag resources.
- New files: `data/minecraft/tags/block/needs_diamond_tool.json`.
- Build files updated: none.

**Rationale / Tradeoffs**
- Kept the requested Diamond+ boundary at the vanilla tag layer; netherite inherits diamond-tier eligibility without a second custom rule or loot-table change.

**Build / Validation**
- Production build: `rtk .\\gradlew.bat clean build --console=plain --no-daemon` passed in 4m33s; existing deprecation warnings remain.
- Tests/checks: Gradle `:test` and `:check` passed; `:testJunit` reported `NO-SOURCE`.
- Archive validation: the exact JAR contains the pickaxe tag, diamond-tool tag, and `data/modernfoundry/loot_table/blocks/cobalt_ore.json`, each containing `modernfoundry:cobalt_ore` where expected; `git diff --check` passed.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.4-NeoForge.jar`; SHA-256 `4a48afbf07d572ee50ef1c8ebaa94c93277575ce3ffc1765fd1a76d69b35418e`.
- Manual validation: not performed; fresh-world Nether mining with diamond and netherite pickaxes remains the gameplay smoke-test gap.

## 2026-08-17 - Restore complete block harvest-tag coverage

**Prompt / Task**
- Audit tool materials and block harvest levels against `References/TinkersConstruct-1.20.1/` and fix every incorrect or missing mining-level/tool-type assignment.

**What Changed**
- Restored the shipped `minecraft` mineable tags for axe, hoe, pickaxe, and shovel.
- Restored the shipped Minecraft and NeoForge wood, stone, iron, gold, diamond, and netherite harvest-tier tags.
- Kept `modernfoundry:cobalt_ore` in the Diamond tier only, so diamond and netherite tools qualify; removed it from the lower Iron/Gold assignments.
- Kept `modernfoundry:seared_fuel_tank` and `modernfoundry:seared_melter` in Stone and out of Gold.
- Confirmed the 93 material-stat files, including mining tier and speed, match the reference after `tconstruct` to `modernfoundry` namespace normalization.

**Steps Taken**
- Read the empty root `TASK.md` and confirmed the active `Neo/1.21.1` branch.
- Compared all 10 shipped harvest/mineable tag files with the corresponding reference files, accounting for the intentional cobalt and seared-fuel-tier corrections.
- Parsed every changed/new tag as JSON and checked the focused tag assignments directly.
- Ran the clean production build and inspected the resulting archive for all harvest tags and the existing cobalt ore loot table.

**Architecture / Module Ownership**
- Relevant resource changes: `src/generated/resources/data/{minecraft,neoforge}/tags/block/` harvest and mineable JSON files.
- Owning module/system: vanilla/NeoForge block harvest tags consumed by Minecraft's correct-tool-for-drops logic.
- Existing logic reused or extracted: existing `BlockTagProvider` assignments, vanilla Diamond-tier inheritance for netherite, and the existing cobalt ore loot table; no Java code or loot-table rewrite was needed.
- Net line change: 514 added lines and 1 removed line across 10 generated tag files; 7 new files and 3 updated files.
- New files: axe, hoe, shovel, iron, gold, netherite, and wood harvest-tag JSON files.
- Build files updated: none.

**Rationale / Tradeoffs**
- Fixed the shipped data at the tag layer where Minecraft decides whether a block breaks with correct drops, instead of adding custom block-break logic or duplicating loot behavior.
- Preserved the requested Diamond+ boundary and existing material-stat values; no unrelated balance changes were introduced.

**Build / Validation**
- Production build: `rtk .\\gradlew.bat clean build --console=plain --no-daemon` passed in 7m37s; existing deprecation warnings remain.
- Tests/checks: Gradle `:test` and `:check` passed; `:testJunit` reported `NO-SOURCE`.
- Static validation: `git diff --check` passed; all 10 tag comparisons passed; all 93 material-stat comparisons passed.
- Archive validation: the exact JAR contains all 10 harvest/tag entries and `data/modernfoundry/loot_table/blocks/cobalt_ore.json`; cobalt is Diamond-only and the cobalt loot table has pools/output.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.4-NeoForge.jar`; SHA-256 `145dfb244cdade4dc47faadbef504974e1bae2b509f5fea2f117e787ff0e8fb8`.
- Manual validation: not performed. Fresh-world Nether mining with diamond and netherite pickaxes, plus client/dedicated-server smoke tests, remain outstanding.

## 2026-08-17 - Fix Crafting Station ore duplication

**Prompt / Task**
- Fix Crafting Station ore duplication: ingredients were not consumed, and Shift + Right Click could fill the inventory with ore blocks or ingots.

**What Changed**
- Mapped compact `CraftingInput` remainder coordinates back to the raw 3x3 Crafting Station slots in `CraftingStationBlockEntity.takeResult`.
- Treated missing remainder entries as empty so the shared consumption path cannot skip an input.

**Steps Taken**
- Read the empty root `TASK.md` and traced the Crafting Station menu, lazy result slot, block entity, and vanilla `CraftingInput.ofPositioned` behavior.
- Confirmed Minecraft compacts non-empty crafting bounds, while the old consumption loop indexed the untrimmed 3x3 inventory directly.
- Updated the single shared result-consumption path without changing recipes, recipe IDs, or output balance.

**Architecture / Module Ownership**
- Relevant class: `tables/block/entity/table/CraftingStationBlockEntity.java`.
- Owning module/system: Crafting Station result consumption and vanilla crafting-grid coordinate mapping.
- Existing logic reused or extracted: `CraftingInput.Positioned` and the existing recipe remainder contract.
- Net line change: 8 additions and 4 removals in the production source; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- The fix preserves vanilla remainder-item behavior while translating compact recipe coordinates to the real table slots; no recipe-specific ore allowlist or special case was added.

**Build / Validation**
- Production build: `rtk .\\gradlew.bat build --console=plain --no-daemon` passed; existing deprecation warnings remain.
- Tests/checks: `rtk .\\gradlew.bat test check --console=plain --no-daemon` passed; `testJunit` reported `NO-SOURCE`.
- Static validation: `rtk git diff --check` passed.
- Archive validation: `build/libs/ModernFoundry-1.21.1-4.1.5-NeoForge.jar` contains `CraftingStationBlockEntity.class`; SHA-256 `06a09cb958eca27753952d45eebe6735a1a931c6ea5f795c3f5c4476ee1ffee2`.
- Manual validation: not performed; live Crafting Station tests with centered ore recipes and Shift + Right Click remain outstanding.

## 2026-08-17 - Restore inventory drops, leaf saplings, and JEI modifier textures

**Prompt / Task**
- Fix reported inventory loss in stations, anvils, and chests; restore pattern-chest slots and pattern insertion/drops; make sky leaves drop saplings; and remove black/purple missing textures from JEI.

**What Changed**
- Registered NeoForge `Capabilities.ItemHandler.BLOCK` providers for the Hilt inventory tables/anvils and the three Tinkers' chest block-entity types.
- Added `TinkerTags.Items.PATTERNS` to `TinkerTags.Items.CHEST_PARTS` in both the provider and shipped generated tag.
- Replaced the always-true loot shim with NeoForge's native `CanItemPerformAbility.canItemPerformAbility(ItemAbilities.SHEARS_DIG)` and removed the unused shim.
- Added the existing `gui/modifiers` directory to the shipped Minecraft block atlas.

**Steps Taken**
- Read the empty root `TASK.md`, traced Hilt's `InventoryBlock.onRemove` and `InventoryBlockEntity.registerItemHandler` paths, and confirmed missing capabilities caused empty chest screens and voided drops.
- Traced the part chest validator, leaf loot provider, generated sky-leaf loot table, and JEI `ModifierIconManager` atlas lookup.
- Confirmed the processed resources and JAR contain the updated atlas, chest tag, and native leaf ability condition.

**Architecture / Module Ownership**
- Relevant class/resource changes: `tables/TinkerTables.java`, `common/data/tags/ItemTagProvider.java`, `common/data/loot/BlockLootTableProvider.java`, `data/modernfoundry/tags/item/chest_parts.json`, and `assets/minecraft/atlases/blocks.json`.
- Owning module/system: NeoForge block capabilities, Tinker table/chest inventories, generated loot/tags, and the JEI modifier icon atlas.
- Existing logic reused or extracted: Hilt's shared inventory capability registration/drop path, existing pattern/chest tags, NeoForge's native loot condition, and existing modifier textures.
- Net line change: 25 additions, 4 removals, and 1 unused compatibility-shim deletion across the production/resource files; required changelog and trace entries appended.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Fixed the shared capability registration boundary so every affected table/chest receives the same slot, automation, and break-drop behavior without block-specific drop code.
- Kept the existing loot and texture assets; only corrected their native registration/atlas exposure.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed after final dead-shim cleanup in 52 seconds; existing deprecation warnings remain.
- Tests/checks: Gradle `test` and `check` passed; `testJunit` reported `NO-SOURCE`; `git diff --check` passed.
- Archive validation: `build/libs/ModernFoundry-1.21.1-4.1.5-NeoForge.jar` contains the updated atlas, chest tag, and sky-leaf loot table; SHA-256 `295a71340ceb605ebdf9aa22745552001fe7827570506d94cb0b8414bcf618fe`.
- Manual validation: not performed; fresh-world station/anvil/chest break-and-replace tests, pattern-chest UI/insertion, sky-leaf harvesting, and JEI visual smoke remain outstanding.
- Tests created or run: no dedicated tests added.

## 2026-08-17 - Fix chest inventory drops and stack limits

**Prompt / Task**
- Make Part, Tinkers', and Cast Chests drop their contents when broken and allow item stacks up to 64.

**What Changed**
- Added shared chest break handling that drops and clears the live chest item handler before Hilt's block-entity removal path runs.
- Enabled normal drops for Cast Chests, which were registered with `dropsItems = false`.
- Raised the Part, Cast, and Tinkers' Chest handler slot limits from 8/4/16 to 64.

**Steps Taken**
- Read the empty root `TASK.md` and traced `ChestBlock`, Hilt's `InventoryBlock.onRemove`, the NeoForge item-handler providers, and all three custom chest handlers.
- Confirmed the Cast Chest registration explicitly disabled drops and that the custom slot limits were 8, 4, and 16.
- Kept the existing capability registrations for menu/automation access while making the shared chest break path independent of capability lookup success.

**Architecture / Module Ownership**
- Relevant classes: `tables/block/ChestBlock.java`, `tables/TinkerTables.java`, and the three `tables/block/entity/chest/*BlockEntity.java` handlers.
- Owning module/system: custom chest block removal and NeoForge `IItemHandler` storage limits.
- Existing logic reused or extracted: Hilt's `InventoryBlock` removal contract, vanilla `Containers.dropItemStack`, the existing chest handlers, and existing capability providers.
- Net line change: 18 additions and 1 removal in `ChestBlock`, 1 registration correction, and 6 handler/comment updates; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- Dropping through the actual chest handler before calling Hilt's cleanup prevents item loss even if the block capability lookup is unavailable; extracting each stack before spawning it prevents handler mutation from clearing the dropped entity's stack, and leaves the normal Hilt path empty.
- The 64 limit removes the custom artificial cap while preserving each item's own maximum stack size and the existing per-slot item validation.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed in 2m32s; existing deprecation warnings remain.
- Tests/checks: Gradle `test` and `check` passed; `testJunit` reported `NO-SOURCE`; `git diff --check` passed.
- Archive validation: `build/libs/ModernFoundry-1.21.1-4.1.5-NeoForge.jar` contains the changed chest classes and does not contain the removed `CanToolPerformAction` shim.
- Exact artifact SHA-256: `1e2badc702a73f54879a0539535caae4e00fe038251185b9ac50d4b6011355da`.
- Manual validation: not performed; live break-and-pickup tests for all three chest types and 64-item insertion remain outstanding.
- Tests created or run: no dedicated tests added.

## 2026-08-17 - Fix Nether slime leaf drops

**Prompt / Task**
- Make slime leaves drop their matching saplings sometimes instead of always dropping leaf blocks, like regular leaves.

**What Changed**
- Reused the existing regular slime-leaf loot helper for Nether Blood and Ichor leaves in `BlockLootTableProvider`.
- Updated the canonical Blood and Ichor generated loot tables so normal harvesting can drop their matching saplings and slimeballs, while Silk Touch or shears still return the leaf block.

**Steps Taken**
- Read the empty root `TASK.md` and traced both foliage-type branches through the loot-table provider.
- Compared the stale Blood and Ichor tables with the already-correct Sky and Earth leaf tables.
- Updated the provider and the two shipped canonical JSON resources, then parsed both JSON files and checked their generated archive entries.

**Architecture / Module Ownership**
- Relevant source/resources: `common/data/loot/BlockLootTableProvider.java` and `data/modernfoundry/loot_table/blocks/{blood,ichor}_slime_leaves.json`.
- Owning module/system: Modern Foundry generated block loot tables for slime foliage.
- Existing logic reused or extracted: `randomDropSlimeBallOrSapling`, `dropSapling`, and the existing native shear-ability condition; no new helper or abstraction.
- Net line change: one existing Nether branch correction plus two generated loot-table updates; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- Fixed the stale shipped data at the runtime resource boundary and kept the existing sapling chances, Fortune behavior, slimeball behavior, Silk Touch behavior, and shears behavior unchanged.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed in 3m11s; existing Gradle deprecation warnings remain.
- Tests/checks: Gradle `test`, `check`, and `testJunit` (`NO-SOURCE`) completed successfully; `git diff --check` passed.
- Archive validation: `build/libs/ModernFoundry-1.21.1-4.1.5-NeoForge.jar` contains both updated leaf loot tables, the chest tag, and the modifier atlas; SHA-256 `b7c39d3e32a68382bf1e85240b014a16f59ee5ad545e76377392bb9069905fae`.
- Manual validation: not performed; in-game harvesting with bare hands/tools, Silk Touch, shears, Fortune, and explosion drops remains outstanding.
- Tests created or run: no dedicated tests added.

## 2026-08-17 - Keep shear-capable tools on sapling drops

**Prompt / Task**
- Stop slime leaves from returning the leaf block instead of the matching sapling when broken.

**What Changed**
- Changed the leaf self-drop dispatch from NeoForge's generic `SHEARS_DIG` ability to a literal `minecraft:shears` item check plus Silk Touch.
- Updated all five shipped slime-leaf loot tables so Kamas, Scythes, and other Tinkers tools with `SHEARS_DIG` receive the normal sapling/propagule-or-slimeball path.
- Kept the generic shears ability for ferns, tall grass, and vines.

**Steps Taken**
- Read the empty root `TASK.md` and verified the Earth table already had a sapling chance for ordinary tools.
- Traced `CanItemPerformAbility`, `ShearsModule`, and the KAMA/SCYTHE tool definitions; those tools expose `SHEARS_DIG`, which selected the leaf-block branch.
- Updated the shared provider condition and canonical Earth, Sky, Blood, Ichor, and Ender leaf tables, then parsed every table and inspected the packaged JSON.

**Architecture / Module Ownership**
- Relevant source/resources: `common/data/loot/BlockLootTableProvider.java` and `data/modernfoundry/loot_table/blocks/*_slime_leaves.json`.
- Owning module/system: Modern Foundry slime-foliage loot generation and shipped block loot resources.
- Existing logic reused or extracted: vanilla `minecraft:match_tool`, existing Silk Touch/sapling/slimeball logic, and the existing generic shear-ability path for non-leaf foliage.
- Net line change: one shared leaf dispatch condition plus five generated leaf-table condition updates; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- This preserves regular vanilla behavior for actual shears and Silk Touch while preventing Tinkers' shear-like harvesting tools from forcing leaf-block drops.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed in 3m26s; existing Gradle deprecation warnings remain.
- Tests/checks: Gradle `test`, `check`, and `testJunit` (`NO-SOURCE`) completed successfully; all five JSON tables parsed; `git diff --check` passed.
- Archive validation: the exact JAR contains all five updated leaf tables, each with `minecraft:match_tool`/`minecraft:shears` for the leaf-block branch; SHA-256 `0a8e1477ecfb20c8db853fc0e988c2b0b9fcee0fa06f2823b28cbecf169c4d2d`.
- Manual validation: not performed; live tests with a KAMA/Scythe, ordinary tool, Silk Touch, vanilla shears, Fortune, and explosions remain outstanding.
- Tests created or run: no dedicated tests added.

## 2026-08-17 - Fix slime leaf item rendering and Blood loot loading

**Prompt / Task**
- Fix Slime Leaves continuing to drop leaf blocks and appearing invisible in the player's hand and as dropped item entities.

**What Changed**
- Removed the invalid `modernfoundry:blood_slime_ball` entry from the shipped Blood slime-leaf loot table; Blood has no registered slime-ball item.
- Added an opaque alpha channel when block colors are reused for block-item colors, making tinted slime-leaf item quads render instead of becoming fully transparent.

**Steps Taken**
- Read the empty root `TASK.md` and traced the shipped loot tables, block/item models, client color aliases, and the Testing instance log.
- Confirmed the log's Blood loot-table parse error and verified that the leaf item models use tinted `block/leaves` quads.
- Parsed all five slime-leaf loot JSON files, checked the Blood table no longer references the unregistered item, and built the project.

**Architecture / Module Ownership**
- Relevant source/resource: `common/ClientEventBase.java` and `data/modernfoundry/loot_table/blocks/blood_slime_leaves.json`.
- Owning module/system: client block-item color registration and generated slime-foliage loot resources.
- Existing logic reused or extracted: the existing block color handlers, loot-table sapling dispatch, and existing model resources; no new helper or abstraction.
- Net line change: one shared color-handler expression and removal of the stale Blood loot pool; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- Minecraft item rendering consumes ARGB colors while block color handlers provide RGB values; adding only the missing opaque alpha fixes the shared alias path without changing foliage colors.
- Removing the invalid Blood item reference lets its already-shipped sapling dispatch load normally; Silk Touch/actual shears behavior remains unchanged.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed in 3m15s; existing Gradle deprecation warnings remain.
- Tests/checks: Gradle `test`, `check`, and `testJunit` (`NO-SOURCE`) completed successfully; all five leaf JSON files parsed; `git diff --check` passed.
- Archive validation: `build/libs/ModernFoundry-1.21.1-4.1.5-NeoForge.jar` contains the corrected Blood loot table, all five leaf item models, the atlas, and `ClientEventBase.class`.
- Exact artifact SHA-256: `69c91a4a8fa2658f9df9bae15c9204b2636f432748a0d41a9e7b5dbf3c78f3a0`.
- Manual validation: not performed; live harvesting and client visual smoke with bare hands/tools, Silk Touch, vanilla shears, and dropped items remain outstanding.
- Tests created or run: no dedicated tests added.

## 2026-08-17 - Make slime leaf drops sapling-only

**Prompt / Task**
- Stop Slime Leaves from dropping their leaf blocks and return the matching saplings instead.

**What Changed**
- Removed the leaf-block self-drop branch from all five slime-leaf loot tables.
- Earth, Sky, Blood, Ichor, and Ender leaves now use their matching sapling or propagule as the harvest output, while existing slimeball and Fortune behavior remains.

**Steps Taken**
- Verified the Testing instance was using the prior build, then traced the current loot tables and `BlockLootTableProvider`.
- Confirmed the player test world contained a vanilla shears stack, which the prior tables intentionally treated as a leaf-block drop.
- Changed the shared sapling helper and Ender-leaf registration, updated all five canonical generated tables, parsed the resources, and checked the packaged archive for leaf-block outputs.
- Rebuilt and synchronized the exact artifact to the Testing Prism instance.

**Architecture / Module Ownership**
- Relevant source/resources: `common/data/loot/BlockLootTableProvider.java` and `data/modernfoundry/loot_table/blocks/*_slime_leaves.json`.
- Owning module/system: Modern Foundry generated block loot tables for slime foliage.
- Existing logic reused or extracted: the existing sapling/Fortune/slimeball loot helpers and explosion handling; no new helper or abstraction.
- Net line change: one shared loot helper, the Ender registration, and five canonical loot tables; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- The leaf item is no longer a possible output for any tool, including vanilla shears or Silk Touch, matching the requested saplings-only behavior.
- Slimeball secondary drops remain gated by the existing shear/Silk Touch exclusion and Fortune chances.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed in 3m11s; existing Gradle deprecation warnings remain.
- Tests/checks: Gradle `test` and `check` passed; `testJunit` reported `NO-SOURCE`; JSON parsing and `git diff --check` passed.
- Archive validation: all five packaged leaf tables contain matching sapling outputs and no leaf-block output names.
- Exact artifact: `build/libs/ModernFoundry-1.21.1-4.1.5-NeoForge.jar`; SHA-256 `9f49be19f2dcac331053be4298a8991c8955df63e6f5f8d30fe793781fc41daf`.
- Testing instance artifact: synchronized to the same SHA-256.
- Manual validation: not performed; live harvesting in Minecraft remains the final smoke-test gap.
- Tests created or run: no dedicated tests added.

## 2026-08-18 - Restore slime-leaf harvesting dispatch

**Prompt / Task**
- Restore normal slime-leaf behavior: shears must drop the leaf block, while ordinary breaking must sometimes drop the matching sapling, such as a Greenheart sapling from Earth slime leaves.

**What Changed**
- Changed the shared slime-leaf sapling helper to reuse vanilla `createSilkTouchOrShearsDispatchTable`.
- Restored the same shears/Silk Touch dispatch and sapling chance in all five shipped slime-leaf loot tables.
- Kept slimeball and Fortune drops restricted to ordinary harvesting.

**Steps Taken**
- Read the empty root `TASK.md` and traced the current provider, vanilla `BlockLootSubProvider` leaves helper, and all five canonical generated loot tables.
- Confirmed the previous saplings-only helper had removed the self-drop dispatch, which explained both missing shears drops and the broken normal-harvest path.
- Updated the shared helper and canonical generated resources, then rebuilt and synchronized the exact JAR to the Testing Prism instance.

**Architecture / Module Ownership**
- Relevant source/resources: `common/data/loot/BlockLootTableProvider.java` and `data/modernfoundry/loot_table/blocks/*_slime_leaves.json`.
- Owning module/system: Modern Foundry generated slime-foliage block loot.
- Existing logic reused or extracted: vanilla `createSilkTouchOrShearsDispatchTable`, the existing sapling/Fortune helper, and existing slimeball pools.
- Net line change: one shared helper correction plus five generated loot-table dispatch restorations; no new files.
- Build files updated: none.

**Rationale / Tradeoffs**
- The native dispatch is the smallest root-cause fix and keeps the mod aligned with Minecraft/NeoForge leaf behavior instead of duplicating shears and Silk Touch predicates.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed in 3m02s; existing Gradle deprecation warnings remain.
- Data task: `rtk .\\gradlew.bat runData --console=plain --no-daemon` passed; this checkout has no active data providers, so tracked generated resources were updated directly from the provider contract.
- Tests/checks: Gradle `check` passed; `testJunit` reported `NO-SOURCE`; all five loot JSON files parsed; `git diff --check` passed.
- Archive validation: the exact JAR contains all five updated slime-leaf loot tables.
- Exact artifact and Testing instance SHA-256: `86f1797b007f1fee023249d4b326e7e2f3a89b8584eb32b913d3ff54f4431a85`.
- Manual validation: not performed; live tests with ordinary tools, Fortune, Silk Touch, and shears remain outstanding.
- Tests created or run: no dedicated tests added.

## 2026-08-25 - Fix Slime armor material-layer rendering

**Prompt / Task**
- Implement the recommended fix for the `ArrayIndexOutOfBoundsException` reported from `SlimeArmorLayer.getArmorResource`.

**What Changed**
- Replaced first-layer indexing with iteration over every `ArmorMaterial.Layer`.
- Passed each layer to `ClientHooks.getArmorTexture`, applied dye tint only when the layer is dyeable, and ignored armor items whose equipment slot is not `HEAD`.
- Removed the obsolete type-based `getArmorResource` helper.
- Added a narrow source-contract regression test for the layer loop and texture-hook call.

**Steps Taken**
- Read the empty `TASK.md`, traced the shared slime armor renderer, and compared its behavior with vanilla 1.21.1 `HumanoidArmorLayer`.
- Added the regression test, attempted the targeted Gradle test, and confirmed Gradle was blocked before test execution by existing checkout-wide missing-symbol errors.
- Applied the renderer fix, ran the equivalent source-contract assertion successfully, and checked the complete source diff for whitespace errors.

**Architecture / Module Ownership**
- Relevant class/module change: `world/client/SlimeArmorLayer.java` and `src/test/java/modernmods/modernfoundry/world/client/SlimeArmorLayerTest.java`.
- Owning module/system: client-side slime entity armor and head-item rendering.
- Existing logic reused or extracted: vanilla material-layer iteration and NeoForge `ClientHooks.getArmorTexture`.
- Net line change: renderer `+9/-18`; one regression test added; no new runtime abstraction.
- New files: one source-contract test.
- Build files updated: none.

**Rationale / Tradeoffs**
- Armor materials can expose zero, one, or multiple layers; iterating the list removes the invalid fixed index and preserves multi-layer textures and dye behavior.
- The existing skull and generic head-item paths remain unchanged; mismatched armor is no longer rendered as a head item.

**Build / Validation**
- Production build or compile-only check: targeted Gradle test was blocked at `compileJava` by unresolved existing classes including `Orientation2D`, `ResourceId`, `ModuleHook`, and `LazyOptional`; a clean retry was blocked by Gradle's generated `build`/NeoForm state before Java compilation completed.
- Manual validation: not performed; live client/in-world armor rendering smoke testing remains outstanding.
- Tests created or run: JUnit test was not reached; equivalent source-contract assertion passed; `git diff --check` passed.

## 2026-08-25 - Fix dynamic-registry smeltery item serialization

**Prompt / Task**
- Implement the recommended fix for the crash caused by saving an enchanted item in a smeltery melting inventory.

**What Changed**
- Added provider-aware `writeToTag` and `readFromTag` overloads to `MeltingModule` and `MeltingModuleInventory`.
- Routed heating-structure save/load and sync paths, plus the legacy melter caller, through the active `HolderLookup.Provider` instead of always using the built-in registry.
- Added a regression test that creates a dynamic enchantment registry and round-trips an enchanted book without changing the NBT schema.

**Steps Taken**
- Read the crash stack and traced the failing `ItemStack.save` call from `MeltingModule` through the melting inventory and heating-structure sync path.
- Reused Minecraft's provider-aware `ItemStack.save` and `ItemStack.parseOptional` APIs, retaining built-in-lookup overloads for callers without a live level.
- Ran the full `check build` verification and inspected the focused JUnit result and final artifact hash.

**Architecture / Module Ownership**
- Relevant class/module change: `smeltery/block/entity/module/MeltingModule`, `MeltingModuleInventory`, `HeatingStructureBlockEntity`, and `MelterBlockEntity`.
- Owning module/system: smeltery melting-inventory persistence and block-entity synchronization.
- Existing logic reused or extracted: Minecraft's active registry provider and existing module/inventory NBT format; no new runtime abstraction.
- Net line change: 68 runtime lines added net across four existing classes; one 84-line regression test added.
- New files: `src/test/java/modernmods/modernfoundry/smeltery/block/entity/module/MeltingModuleTest.java`.
- Build files updated: none.

**Rationale / Tradeoffs**
- Minecraft 1.21.1 enchantments are resolved through a dynamic registry that `TagUtil.BUILTIN_LOOKUP` cannot access. Passing the level's provider fixes the source failure while preserving existing serialized keys and compatibility wrappers.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat check build --console=plain --no-daemon"` passed in 7m36s; existing Gradle deprecation warnings remain.
- Tests/checks: the `test` task reported 1 test, 0 failures, 0 errors; `testJunit` reported `NO-SOURCE`.
- Artifact: `build/libs/ModernFoundry-1.21.1-4.1.6-NeoForge.jar`; SHA-256 `7834212b42e79ca9c6965903ba14ef85aca5f3a62dc080e17f255ab451ce29dd`.
- Manual validation: not performed; live Minecraft world, client synchronization, and dedicated-server smoke testing remain outstanding.
- Tests created or run: `MeltingModuleTest.providerAwareSerializationRoundTripsEnchantedStack` passed.

## 2026-08-25 - Build latest Modern Foundry JAR

**Prompt / Task**
- Build the latest Modern Foundry JAR from the current checkout.

**What Changed**
- Rebuilt the configured 1.21.1-4.1.6 NeoForge artifact; this build task made no source changes.

**Steps Taken**
- Read the empty `TASK.md` and preserved the existing dirty worktree.
- Ran the explicit fresh-JAR Gradle task with the repository wrapper.
- Verified the artifact path, size, archive entries, timestamp, and SHA-256.

**Architecture / Module Ownership**
- Relevant class/module change: none; Gradle `jar` packaging only.
- Owning module/system: project build and release artifact packaging.
- Existing logic reused or extracted: the existing Gradle wrapper and `jar` task.
- Net line change: documentation only.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Used `jar --rerun-tasks` to force a fresh artifact while leaving the user's uncommitted source and asset changes intact.

**Build / Validation**
- Production build: `rtk cmd.exe /d /c ".\\gradlew.bat jar --rerun-tasks --console=plain --no-daemon"` passed in 4m37s; 27 actionable tasks, with 100 existing compiler warnings.
- Artifact: `build/libs/ModernFoundry-1.21.1-4.1.6-NeoForge.jar`; 23,381,319 bytes; SHA-256 `fffa8566c1cdc326eb8b93f9e3f7f71f8862615aa38c8c04f1495c458f855eb7`.
- Archive check: `META-INF/neoforge.mods.toml` and the crowbar texture path are present.
- Manual validation: not performed; live Minecraft client, dedicated-server, and in-world smoke testing remain outstanding.
- Tests created or run: no test task was requested or run; the JAR task compiled and packaged the current source.

## 2026-08-25 - Expose smeltery duct fluid capability

**Prompt / Task**
- Make compatible fluid pipes able to import and export fluids through smeltery ports.

**What Changed**
- Registered the existing duct block-entity fluid handler with NeoForge's native `Capabilities.FluidHandler.BLOCK` capability.
- Kept the existing mode-aware port wrapper, so input/output restrictions continue to apply to external transfers.
- Documented compatible native fluid-pipe interoperability in `README.md` and `CHANGELOG.md`.

**Steps Taken**
- Traced `TinkerSmeltery.registerCapabilities`, `DuctBlockEntity`, `DuctTankWrapper`, and `SmelteryInputOutputBlockEntity`.
- Added the duct registration beside the existing drain registration.
- Preserved the unrelated dirty crowbar assets, tests, and smeltery edits.

**Architecture / Module Ownership**
- Relevant class/module change: `smeltery/TinkerSmeltery.java` capability registration.
- Owning module/system: NeoForge block fluid capabilities and smeltery fluid-port handlers.
- Existing logic reused or extracted: `registerFluid(...)`, `DuctTankWrapper`, and `PortFluidHandler`.
- Net line change: 1 production line, plus required documentation entries.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Native capability exposure lets Mekanism, Pipez, EnderIO, Create, and other compatible transport mods discover the port without hard dependencies or per-mod adapters.

**Build / Validation**
- Production compile: `rtk proxy cmd.exe /d /c ".\\gradlew.bat compileJava --console=plain --no-daemon"` passed with the repository's existing deprecation warnings.
- Production build: `rtk proxy cmd.exe /d /c ".\\gradlew.bat build -x test --console=plain --no-daemon"` passed; the JAR and generated resources were produced.
- Clean full build: production compilation and JAR packaging passed, but `compileTestJava` was blocked by the pre-existing untracked `CrowbarItemTest` referencing the not-yet-created `CrowbarItem`.
- Focused test: blocked by the same unrelated test-compilation error.
- `git diff --check`: passed.
- Manual validation: no live Minecraft, pipe-mod, client, dedicated-server, or multiplayer smoke test performed.

## 2026-08-25 - Add FTB Ultimine mining-tool compatibility

**Prompt / Task**
- Allow Modern Foundry tools to use FTB Ultimine when FTB Ultimine is active.

**What Changed**
- Added the `ftbultimine:included_tools` item tag contribution for Modern Foundry's existing primary and stone harvest tags.
- Kept the broad harvest tag out so daggers, swords, cleavers, and swashers are not newly included as Ultimine tools.
- Added a resource regression test and documented the compatibility.

**Steps Taken**
- Read the checked-in FTB Ultimine source and traced its `included_tools` validation path and Modern Foundry's harvest tags.
- Wrote the regression test first, confirmed the missing-resource red condition, then added the minimal data tag.
- Processed the resource, ran focused validation, built the production artifact, and reviewed the final diff.

**Architecture / Module Ownership**
- Relevant resource/test change: `data/ftbultimine/tags/item/included_tools.json` and `FTBUltimineCompatibilityTest`.
- Owning module/system: optional data-pack compatibility between Modern Foundry harvest tools and FTB Ultimine.
- Existing logic reused or extracted: Modern Foundry's `modifiable/harvest/primary` and `modifiable/harvest/stone` tags; no runtime integration or dependency added.
- Net line change: one 7-line resource, one 29-line regression test, and documentation entries; no Java runtime changes.
- New files: one compatibility resource and one test.
- Build files updated: none.

**Rationale / Tradeoffs**
- FTB Ultimine already exposes an item allow tag, so a resource-only contribution avoids an optional compile/runtime dependency and leaves normal Modern Foundry behavior unchanged.
- The narrower existing harvest tags exclude Modern Foundry's weapon entries while covering the block-mining tools.

**Build / Validation**
- Production build: `rtk cmd /d /c ".\\gradlew.bat build -x test --console=plain --no-daemon"` passed; the resource was present in the processed output and packaged JAR.
- Focused test: `rtk cmd /d /c ".\\gradlew.bat test --tests modernmods.modernfoundry.compat.FTBUltimineCompatibilityTest -x compileTestJava --console=plain --no-daemon"` passed using the freshly compiled test class.
- Resource validation: JSON parsing confirmed `replace: false` with only the primary and stone tags; `git diff --check` passed.
- Full test limitation: the normal test task remains blocked by the pre-existing dirty `CrowbarItemTest` referencing a missing `CrowbarItem` class; no unrelated files were changed.
- Manual validation: no live Minecraft/FTB Ultimine client, dedicated-server, multiplayer, or gameplay smoke test performed.

## 2026-08-25 - Snapshot smeltery tank update packets

**Prompt / Task**
- Diagnose and fix the client disconnect reported when Mekanism pipes transfer fluid from a smeltery.

**What Changed**
- `SmelteryTankUpdatePacket` now deep-copies the fluid list and each `FluidStack` when constructed, so asynchronous Netty encoding cannot iterate the live smeltery tank list while it changes.
- Added a regression test covering list removal and stack-amount mutation after packet creation.
- Marked the built-in fluid registry as synced in the shared packet-test fixture so `FluidStack` network codecs can run in isolation.

**Steps Taken**
- Traced the Prism log's `ConcurrentModificationException` from packet encoding back to `SmelteryTank.syncFluids()` passing its mutable `fluids` list.
- Wrote and ran the regression test red; it encoded zero fluids after the source list was cleared.
- Added the minimal constructor snapshot, ran the focused test green, and reviewed the changed files.

**Architecture / Module Ownership**
- Relevant class/module change: `smeltery/network/SmelteryTankUpdatePacket` and its packet regression test.
- Owning module/system: smeltery fluid synchronization across the server thread and Netty network thread.
- Existing logic reused or extracted: the existing packet codec and `SmelteryTank.syncFluids()` call path; no pipe-mod dependency or adapter was added.
- Net line change: one packet constructor, one test-fixture registry entry, and one new regression test; no changes to the existing fluid capability implementation.
- New files: `src/test/java/modernmods/modernfoundry/smeltery/network/SmelteryTankUpdatePacketTest.java`.
- Build files updated: none.

**Rationale / Tradeoffs**
- Snapshotting at the packet boundary fixes the shared race for every smeltery fluid update, including external imports and exports, without locking the live tank or adding integration-specific code.

**Build / Validation**
- Red regression: focused test failed before the fix because the packet observed the cleared source list.
- Focused regression: `.\gradlew.bat test --tests modernmods.modernfoundry.smeltery.network.SmelteryTankUpdatePacketTest -x compileTestJava --console=plain --no-daemon` passed.
- Production build: `.\gradlew.bat build -x test --console=plain --no-daemon` passed.
- Full test limitation: normal `compileTestJava` remains blocked by the pre-existing dirty `CrowbarItemTest` referencing missing `CrowbarItem`.
- Manual validation: no live Prism/Mekanism client, pipe transfer, dedicated-server, or multiplayer smoke test performed.

## 2026-09-02 - Fix pre-world enchantment packet decoding

**Prompt / Task**
- Fix the intermittent multiplayer disconnect caused by `Enchantment registry is unavailable` while clients join a Modern Foundry server.

**What Changed**
- `UpdateModifiersPacket` now resolves enchantments from the `RegistryFriendlyByteBuf` registry access supplied by NeoForge during packet encoding and decoding.
- Retained the existing `CommonHooks.resolveLookup` fallback for direct non-network `FriendlyByteBuf` callers.
- Added a regression test that decodes an enchantment mapping before a client world exists.

**Steps Taken**
- Read the issue report and traced `modernfoundry:network/20` through Hilt's packet codec into `UpdateModifiersPacket`.
- Confirmed NeoForge's network codec supplies `RegistryFriendlyByteBuf`, while `CommonHooks.resolveLookup` relies on the current server or client world and returns no client lookup before world creation.
- Wrote the regression test first, observed it fail with the pre-fix lookup, restored the buffer-based lookup, and reran it successfully.
- Preserved the unrelated dirty Crowbar files and existing documentation changes.

**Architecture / Module Ownership**
- Relevant class/test: `library/modifiers/UpdateModifiersPacket` and `UpdateModifiersPacketTest`.
- Owning module/system: Modern Foundry modifier synchronization over Hilt/NeoForge custom payloads.
- Existing logic reused or extracted: NeoForge's registry-aware network buffer; no Hilt API or packet format change.
- Net line change: one packet lookup path and one regression test; changelog and trace entries appended.
- New files: `src/test/java/modernmods/modernfoundry/library/modifiers/UpdateModifiersPacketTest.java`.
- Build files updated: none.

**Rationale / Tradeoffs**
- The packet must use the connection's registry snapshot because its decode can occur before `Minecraft.level` is initialized. The fallback keeps ordinary direct-buffer callers compatible.

**Build / Validation**
- Production compile: `rtk cmd.exe /d /c ".\\gradlew.bat compileJava --console=plain --no-daemon"` passed with existing deprecation warnings.
- Red regression: the reverted focused test failed at the expected no-throw assertion with 1 failed test.
- Green regression: `rtk cmd.exe /d /c ".\\gradlew.bat test --tests modernmods.modernfoundry.library.modifiers.UpdateModifiersPacketTest --init-script C:\\Users\\Zach\\AppData\\Local\\Temp\\modernfoundry-test-init.gradle --console=plain --no-daemon"` passed with 1 test and 0 failures; the temporary init script excluded only the unrelated missing-Crowbar test and was removed afterward.
- Full test limitation: normal `compileTestJava` remains blocked by the pre-existing untracked `CrowbarItemTest` referencing missing `CrowbarItem`.
- Manual validation: no live Minecraft client, dedicated server, or multiplayer join smoke test performed.

## 2026-09-02 - Fix sand cast recipe tags

**Prompt / Task**
- Correct the sand cast recipe inputs from `c:sand/colorless` and `c:sand/red` to `c:sands`.

**What Changed**
- Updated the inactive recipe providers to use NeoForge's `Tags.Items.SANDS` constant.
- Updated all 58 checked-in generated recipes containing the stale sand tag paths.

**Steps Taken**
- Read `TASK.md` and the project instructions.
- Traced the generated recipe inputs to `SmelteryRecipeProvider` and `ICastCreationHelper`.
- Confirmed `Tags.Items.SANDS` exists in the project's NeoForge 21.1.240 dependency.
- Preserved existing unrelated dirty work and documentation changes.

**Architecture / Module Ownership**
- Relevant classes/resources: `SmelteryRecipeProvider`, `ICastCreationHelper`, and generated smeltery recipe JSON.
- Owning module/system: Modern Foundry smeltery recipe data.
- Existing logic reused or extracted: NeoForge's shared `Tags.Items.SANDS` tag.
- Net line change: four provider references, 58 generated tag values, and required log entries.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- The checked-in generated resources are runtime source in this checkout, while the provider references keep future recipe generation aligned with the same shared tag.

**Build / Validation**
- Modified recipe JSON validation: all 58 changed files parsed successfully.
- Stale-tag scan: no `c:sand/colorless` or `c:sand/red` references remain under `src`.
- Production compile: `rtk cmd.exe /d /c ".\\gradlew.bat compileJava --console=plain --no-daemon"` passed.
- Tests: not run; this is a literal recipe-tag correction with no new behavior code.
- Manual validation: no live Minecraft client or recipe-crafting smoke test performed.

## 2026-09-02 - Fix Crafting Station ingredient duplication

**Prompt / Task**
- Fix the reported Crafting Station exploit where crafting produces the result without consuming the grid materials.

**What Changed**
- `CraftingStationBlockEntity.takeResult` now writes consumed stacks and crafting remainders to the calculated raw 3x3 inventory slot instead of the compact recipe index.
- Added a regression test for a vertically positioned two-input recipe.

**Steps Taken**
- Read `TASK.md` and the project instructions.
- Traced Crafting Station result taking through `CraftingStationContainerMenu`, `LazyResultContainer`, and `CraftingStationBlockEntity.takeResult`.
- Confirmed `CraftingInput.ofPositioned` compacts the two inputs to a 1x2 recipe with a raw-grid offset, while the existing writes still used compact indices.
- Wrote the regression test first, observed it fail because the positioned ingredient remained in the station, then changed the three writes to use the calculated slot.
- Reviewed the changed source, test, and required project logs.

**Architecture / Module Ownership**
- Relevant class/test: `CraftingStationBlockEntity` and `CraftingStationBlockEntityTest`.
- Owning module/system: Crafting Station inventory consumption and vanilla 1.21.1 crafting-remainder handling.
- Existing logic reused or extracted: the existing `CraftingInput.Positioned` coordinate translation; no recipe-specific exceptions or new abstraction.
- Net line change: three production write targets, one regression test, and required documentation entries.
- New files: `src/test/java/modernmods/modernfoundry/tables/block/entity/table/CraftingStationBlockEntityTest.java`.
- Build files updated: none in the final change; a temporary test-source exclusion for an unrelated missing-Crowbar test was removed after focused validation.

**Rationale / Tradeoffs**
- The calculated `slot` is the single source of truth for mapping compact recipe coordinates back to the station's backing inventory. Using it in every branch fixes both single-item consumption and remainder merging without changing recipe behavior.

**Build / Validation**
- Red regression: focused test failed as expected because the positioned ingredient remained after `takeResult`.
- Green regression: `rtk cmd.exe /d /c ".\\gradlew.bat test --tests modernmods.modernfoundry.tables.block.entity.table.CraftingStationBlockEntityTest --console=plain --no-daemon --no-watch-fs"` passed with 1 test and 0 failures; the temporary exclusion only bypassed the unrelated existing missing-Crowbar test.
- Full test limitation: normal `compileTestJava` remains blocked by the existing `CrowbarItemTest` referencing missing `CrowbarItem`.
- Manual validation: no live Minecraft client, dedicated server, multiplayer, or Crafting Station gameplay smoke test performed.

## 2026-10-09 - Fix Mattock slime log drops

**Prompt / Task**
- A Mattock chopping a slime tree is not treated as an axe and drops no logs, although it works on vanilla trees.

**What Changed**
- Added `src/generated/resources/data/minecraft/tags/block/logs.json` and `src/generated/resources/data/minecraft/tags/item/logs.json`, each containing `#modernfoundry:slimy_logs`.

**Steps Taken**
- `TASK.md` was empty; scope came from the user report.
- Traced the Mattock definition in `ToolDefinitionDataProvider`: its effective-block check uses `modernfoundry:mineable/mattock`, which covers axe blocks only through `#minecraft:logs`.
- Confirmed that slime logs and wood are created with `requiresCorrectToolForDrops()` in `TinkerWorld.createSlimewood`, so a tool that is not effective on them gets no drops.
- Found that `BlockTagProvider` adds `SLIMY_LOGS` to `BlockTags.LOGS` and `ItemTagProvider` copies it to `ItemTags.LOGS`, but neither generated file was ever shipped. Datagen is inactive in this checkout, and the earlier tag restoration (`8c871ec8`) only covered the `mineable/*` and `needs_*_tool` tags.
- Added both files to match the provider output. Confirmed the singular `tags/block` and `tags/item` paths are not excluded from the jar in `build.gradle`.

**Architecture / Module Ownership**
- Relevant class/module change: generated vanilla tag resources only; no Java changes.
- Owning module/system: world slime wood tags and tool harvest (`IsEffectiveModule`).
- Existing logic reused or extracted: the existing `modernfoundry:slimy_logs` block and item tags.
- Net line change: +10 across two new JSON files, plus the required documentation entries.
- New files: `data/minecraft/tags/block/logs.json`, `data/minecraft/tags/item/logs.json`.
- Build files updated: none.

**Rationale / Tradeoffs**
- Fixed the missing tag rather than special-casing the Mattock. This also restores other `#minecraft:logs` consumers that were broken for slime wood: `modernfoundry:tree_log`, used by tree-felling tools; vanilla leaf-distance checks; and the `SlimeTreeFeature` log replacement check.
- `minecraft:logs_that_burn` is left out because no slime wood is registered as burnable, which matches the provider.

**Build / Validation**
- Production build: after rebasing onto `Neo/1.21.1` (which includes the removal of the orphaned `CrowbarItemTest`), `sh ./gradlew build --console=plain` passed with Temurin 21, including tests. The built jar contains both new tag files.
- JSON validation: both new files parse with `jq`, and the referenced `modernfoundry:slimy_logs` block and item tags exist.
- Manual validation: ran `runClient` and loaded a world with no tag-loading errors for `minecraft:logs` or `modernfoundry` tags. The user confirmed in-game that Mattocks now drop slime logs.
- Tests created or run: no new tests; the existing suite ran as part of `build`.

## 2026-10-09 - Restore remaining vanilla slime wood tags

**Prompt / Task**
- Restore the other vanilla slime wood tags that the tag providers declare but that were never shipped.

**What Changed**
- Added 13 block tags under `src/generated/resources/data/minecraft/tags/block/`: `planks`, `wooden_slabs`, `wooden_stairs`, `wooden_fences`, `fence_gates`, `wooden_doors`, `wooden_trapdoors`, `wooden_buttons`, `wooden_pressure_plates`, `standing_signs`, `wall_signs`, `ceiling_hanging_signs`, `wall_hanging_signs`.
- Added 12 item tags under `src/generated/resources/data/minecraft/tags/item/`: the `ItemTagProvider` copies of the above (`signs` and `hanging_signs` for signs) plus `non_flammable_wood`.
- Changed the 60 `remove` entries in `minecraft/tags/block/mineable/axe.json` from `tconstruct:` to `modernfoundry:`.

**Steps Taken**
- Read `BlockTagProvider.addWorld`/`addWoodTags` and `ItemTagProvider` (wood section, `addNonFlammableTag`) to get the exact tag contents.
- Confirmed the providers are excluded from compilation in `build.gradle`, so datagen cannot produce these files. Wrote them with a one-off script that refused to overwrite existing files, keeping the provider's entry order.
- Confirmed the `c:fences/wooden` and `c:fence_gates/wooden` tags were already shipped.
- Found that vanilla `mineable/axe` includes `#minecraft:planks` and the `#minecraft:wooden_*` tags, so adding slime planks would also make them axe-mineable unless the provider's removal list applied. Checked the NeoForge 21.1 `TagLoader`: `remove` entries are applied in file order after earlier entries are resolved, so a corrected removal list does take effect.
- Checked that every `modernfoundry:` ID and tag referenced from `data/minecraft/tags/{block,item}` resolves to an existing blockstate, item model, or tag file.

**Architecture / Module Ownership**
- Relevant class/module change: generated tag resources only; no Java changes.
- Owning module/system: world slime wood tags and tool harvest tags.
- Existing logic reused or extracted: existing `modernfoundry:slimy_planks` and per-wood `*_logs` tags.
- Net line change: 25 new JSON tag files; 60 namespace changes in `axe.json`.
- New files: the 25 tag files listed above.
- Build files updated: none.

**Rationale / Tradeoffs**
- `non_flammable_wood` ships together with `planks` and the other wooden tags. Vanilla furnace fuel in 1.21.1 grants burn time to `#minecraft:planks` and the wooden tags unless an item is in `non_flammable_wood`, so without it, slime wood would become fuel.
- Slime planks joining `#minecraft:planks` lets them craft vanilla planks recipes (sticks, crafting tables, chests, and so on), which matches the provider's intent.
- Leaves and saplings (`minecraft:leaves`, `minecraft:saplings`) are also declared but unshipped. They were left for a separate change because they aren't wood.

**Build / Validation**
- Production build: `sh ./gradlew build --console=plain` passed with Temurin 21, including tests.
- JSON validation: all files under `data/minecraft/tags/{block,item}` parse with `jq`, and all referenced IDs resolve.
- Manual validation: not performed in-game for this change.
- Tests created or run: no new tests; the existing suite ran as part of `build`.

## 2026-10-09 - Keep slime signs out of furnace fuel

**Prompt / Task**
- Fix the code review findings on PR #12: slime signs had become furnace fuel, the log entries said otherwise, and the new tag JSON files had no trailing newline.

**What Changed**
- Added the standing and hanging sign items for all four slime woods to `src/generated/resources/data/minecraft/tags/item/non_flammable_wood.json`.
- Added `getSign()` and `getHangingSign()` items to `ItemTagProvider.addNonFlammableTag` so the provider matches the shipped tag.
- Added a trailing newline to the JSON tag files added in this PR, matching existing generated files.

**Steps Taken**
- Confirmed NeoForge 21.1's `furnace_fuels` data map gives `#minecraft:signs` and `#minecraft:hanging_signs` burn time unless the item is in `#minecraft:non_flammable_wood`, and that `addNonFlammableTag` listed no signs.
- Inserted the sign entries per wood ahead of its log tag with a one-off script, then checked every changed JSON file with `jq`.

**Architecture / Module Ownership**
- Relevant class/module change: `ItemTagProvider` (datagen source, excluded from compilation) and generated item tags.
- Owning module/system: world slime wood tags and the vanilla furnace fuel data map.
- Existing logic reused or extracted: the existing `non_flammable_wood` tag.
- Net line change: +8 tag entries, +1 provider line, plus trailing newlines.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Vanilla's nether-wood signs are non-flammable, so slime signs, which share every other non-flammable trait, follow them. This keeps the earlier CHANGELOG claim that slime wood can't be used as fuel accurate.

**Build / Validation**
- JSON validation: every changed JSON file parses with `jq`.
- Production build: `sh ./gradlew build --console=plain` passed in the worktree, including tests.
- Manual validation: not performed in-game.
- Tests created or run: no new tests.

## 2026-10-09 - Restore missing vanilla gameplay tags

**Prompt / Task**
- Review the codebase for other tags like the slime wood ones (declared by the tag providers but never shipped), then fix the ones that cause visible gameplay bugs as the first of two PRs.

**What Changed**
- Added block tags under `src/generated/resources/data/minecraft/tags/block/`: `climbable`, `walls`, `fences`, `beacon_base_blocks`.
- Added item tags under `src/generated/resources/data/minecraft/tags/item/`: `arrows`, `beacon_payment_items`, `trim_materials`, `cluster_max_harvestables`.
- Added damage type tags under `src/generated/resources/data/minecraft/tags/damage_type/`: `is_fire`, `is_explosion`, `is_freezing`, `is_projectile`, `witch_resistant_to`, `bypasses_armor`, `bypasses_effects`, `bypasses_enchantments`, `bypasses_cooldown`, `avoids_guardian_thorns`.
- Changed `ceramics/tags/block/cistern_connections.json` from `tconstruct:` to `modernfoundry:` faucet IDs.

**Steps Taken**
- Audited every vanilla and NeoForge tag constant referenced in `common/data/tags/*Provider.java`, resolving IDs from the Minecraft 1.21.1 and NeoForge 21.1.240 sources. Found that almost every `minecraft:` tag the providers write is unshipped, while the `c:` and `modernfoundry:` tags are mostly present.
- Checked the consuming vanilla/NeoForge code for the gameplay-visible gaps: `IBlockExtension.isLadder` (`BlockTags.CLIMBABLE`), `ProjectileWeaponItem.ARROW_ONLY` (`ItemTags.ARROWS`), `BeaconBlockEntity`/`BeaconMenu`, `WallBlock`, `FenceBlock`, and the amethyst cluster loot table (`#minecraft:cluster_max_harvestables`). Confirmed `ModifiableArrowItem` extends `ArrowItem`, so vanilla bows fire it as a Modern Foundry arrow.
- Wrote the files from the provider code (`BlockTagProvider`, `ItemTagProvider`, `DamageTypeTagProvider`), keeping provider entry order, using a script that refused to overwrite existing files. Took trim material item IDs from the shipped `trim_material` data and cross-checked them against the provider list.
- Confirmed all 89 referenced IDs resolve to a blockstate, item model, damage type, or tag file.
- The cistern error in the earlier `runClient` log came from this file, not from the Ceramics mod as first reported.

**Architecture / Module Ownership**
- Relevant class/module change: generated tag resources only; no Java changes.
- Owning module/system: smeltery blocks, materials, tools, and damage types.
- Existing logic reused or extracted: existing `c:storage_blocks/*` and `c:ingots/*` tags, and existing damage type data.
- Net line change: 18 new JSON files and 2 changed IDs in the cistern tag.
- New files: the 18 tag files listed above.
- Build files updated: none.

**Rationale / Tradeoffs**
- Matched the provider exactly, including its choices (for example, soulsteel blocks are beacon bases but soulsteel ingots are not beacon payment, and beacon tags use the shared `c:` metal tags, so other mods' blocks and ingots of those metals qualify too).
- The remaining unshipped `minecraft:` tags (tool type tags, slime leaves and saplings, slime grass behaviour, soul glass, piglin tags, `dragon_immune`, `frog_food`, and others) are left for a follow-up PR because they're compatibility or polish fixes.

**Build / Validation**
- Production build: `sh ./gradlew build --console=plain` passed with Temurin 21, including tests. The jar contains all 18 new tag files.
- JSON validation: all new and changed files parse with `jq`, and all referenced IDs resolve.
- Manual validation: in `runClient`, the log showed no tag-loading errors (the previous `ceramics:cistern_connections` error is gone). The user confirmed in-game that seared ladders are climbable, seared walls connect to cobblestone walls, a vanilla bow fires Modern Foundry arrows, a cobalt block base activates a beacon, and a cobalt ingot pays for a beacon effect. Armor trims, amethyst cluster drops, and damage type behaviour were not tested in-game.
- Tests created or run: no new tests; the existing suite ran as part of `build`.
- Found separately: `ModifiableArrow` keeps an empty vanilla pickup stack, so `AbstractArrow.addAdditionalSaveData` throws "Cannot encode empty ItemStack" and the arrow is dropped on save. This predates this change and isn't fixed here.

## 2026-10-09 - Fix Modern Foundry arrows failing to save

**Prompt / Task**
- Fix the `Cannot encode empty ItemStack` error logged for `entity.modernfoundry.arrow` during world saves, found while testing vanilla bows with Modern Foundry arrows.

**What Changed**
- `ModifiableArrow.setStack` now also sets vanilla's pickup stack via `setPickupItemStack`.
- `ModifiableArrow.getDefaultPickupItem` returns a Modern Foundry arrow item instead of an empty stack.

**Steps Taken**
- Traced the stack trace: `AbstractArrow.addAdditionalSaveData` always saves `pickupItemStack`, and 1.21.1's `ItemStack.save` throws on an empty stack. `ModifiableArrow` passed `ItemStack.EMPTY` to both `AbstractArrow` constructors and never set the field, keeping the real item only in its own `stack` field.
- Checked the other `AbstractArrow` subclasses: `ThrownTool` already calls `setPickupItemStack` alongside its own stack, and the crystalshot entity returns a non-empty default, so only `ModifiableArrow` was affected.
- Mirrored the `ThrownTool` pattern in `setStack`, which runs on creation (bows, crossbows, dispensers, throwing) and on load. Changed the default so vanilla's field initialiser and load fallback never produce an empty stack, for example on a bare `/summon`.

**Architecture / Module Ownership**
- Relevant class/module change: `tools/entity/ModifiableArrow.java`.
- Owning module/system: ranged tools, arrow entity persistence.
- Existing logic reused or extracted: vanilla `AbstractArrow.setPickupItemStack`, as `ThrownTool` already does.
- Net line change: +3/-1 in `ModifiableArrow.java`, plus required documentation entries.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Pickup behaviour is unchanged: `ModifiableArrow` still overrides `getPickupItem` to return its own stack. Vanilla's field only needs to be valid for saving and its slot access.
- Arrows lost before this fix can't be recovered, because they were never written to disk.

**Build / Validation**
- Production build: `sh ./gradlew build --console=plain` passed with Temurin 21, including tests.
- Manual validation: in `runClient`, fired a Modern Foundry arrow into a block, saved and quit to title, and reloaded the world. The save logged no errors (previously `Cannot encode empty ItemStack`), and the arrow was still stuck in the block after reload.
- Tests created or run: no new tests; the existing suite ran as part of `build`.

## 2026-10-09 - Restore remaining vanilla tags and add Tree Physics roots

**Prompt / Task**
- The maintainer asked for all fixes in one PR. Add every remaining tag the providers declare but don't ship, plus the Tree Physics roots tag, to the same branch.

**What Changed**
- Added block tags under `src/generated/resources/data/minecraft/tags/block/`: `leaves`, `saplings`, `wart_blocks`, `enderman_holdable`, `sword_efficient`, `replaceable`, `replaceable_by_trees`, `azalea_root_replaceable`, `flower_pots`, `guarded_by_piglins`, `piglin_repellents`, `impermeable`, `soul_speed_blocks`, `soul_fire_base_blocks`, `dragon_immune`, `strider_warm_blocks`.
- Added item tags under `src/generated/resources/data/minecraft/tags/item/`: `leaves`, `saplings`, `soul_fire_base_blocks`, `piglin_loved`, `piglin_repellents`, `lectern_books`, `bookshelf_books`, `pickaxes`, `shovels`, `axes` (with `minotaur_axe` optional, as the provider declares), `hoes`, `swords`, `freeze_immune_wearables`.
- Added `minecraft/tags/entity_type/frog_food.json`.
- Added `treephysics/tags/block/roots.json` containing `#modernfoundry:slimy_soil` and `#modernfoundry:enderbark/roots`.

**Steps Taken**
- Read the provider code for each tag (`BlockTagProvider.addCommon`/`addWorld`/`addSmeltery`/`addFluids`, `ItemTagProvider` tool, armor, piglin, and book sections, `EntityTypeTagProvider`) and expanded enum objects in `FoliageType` and `GlassColor` order.
- Built a registered-ID list from the `en_us.json` lang keys, because item models don't cover tools. Checked all 144 references against it, blockstates, and shipped tag files.
- Confirmed `ModifiableItem` overrides `isEnchantable`, `isBookEnchantable`, and `supportsEnchantment` (curses only). Adding tools to the vanilla tool tags, which feed the `enchantable/*` tags, therefore doesn't make them enchantable.
- Found `ItemTags.FREEZE_IMMUNE_WEARABLES` through `addArmorTags`, which the first audit pass didn't parse. The other `addArmorTags` targets are `modernfoundry:` or `c:` tags that already ship.
- Re-ran the audit: no remaining vanilla tag that the providers write is unshipped, except `logs_that_burn`, which is empty on purpose.
- Tree Physics: read its `TreeResult` and `FloodFillUtil`. A log structure counts as a tree only if a log sits on `treephysics:roots`, which vanilla trees get through a `TreeFeature` mixin that Modern Foundry's slime tree features don't hit. `#modernfoundry:slimy_soil` contains only Modern Foundry blocks, so vanilla dirt is unaffected. The tag has no effect without Tree Physics installed.

**Architecture / Module Ownership**
- Relevant class/module change: generated tag resources only; no Java changes.
- Owning module/system: world (slime foliage, soil), smeltery (glass, fluids), tools and armor, and the Tree Physics integration.
- Existing logic reused or extracted: existing `modernfoundry:` tags (`slimy_leaves`, `slimy_saplings`, `slimy_soil`, `enderbark/roots`, `congealed_slime`, `guides`, `casts/gold`).
- Net line change: 31 new JSON files plus required documentation entries.
- New files: the 31 tag files listed above.
- Build files updated: none.

**Rationale / Tradeoffs**
- Tree Physics' default `remove_rooted_dirt` turns the root block under a felled trunk into vanilla dirt, so one slime soil block per felled slime tree becomes dirt. Log structures that players build on slime soil will also count as trees, as builds on rooted dirt do with vanilla trees.

**Build / Validation**
- Production build: `sh ./gradlew build --console=plain` passed with Temurin 21, including tests. The jar contains 91 `minecraft:`/`treephysics:` tag files.
- JSON validation: all new files parse, and all 144 references resolve.
- Manual validation: in `runClient`, the world loaded with no tag-loading errors. The user confirmed in-game that piglins pick up a gold item frame, a Tinkers guide book can be placed on a lectern, and frogs eat tiny Modern Foundry slimes. Not tested in-game: tool type tags (only visible to other mods), slime plant tags (`sword_efficient`, `replaceable`, `replaceable_by_trees`, `azalea_root_replaceable`; the plants already break instantly and are replaceable through their block properties, so these only affect vanilla swords, tree growth, and worldgen), glass, strider, dragon, freezing, and enderman tags, and Tree Physics, which isn't in the dev environment.
- Tests created or run: no new tests; the existing suite ran as part of `build`.

## 2026-10-09 - Restore armor trim texture atlases

**Prompt / Task**
- While testing the trim materials tag, an iron chestplate trimmed with a cobalt ingot rendered as a magenta and black missing texture on the smithing table preview.

**What Changed**
- Added `src/main/resources/assets/minecraft/atlases/armor_trims.json`: paletted permutations of the 16 vanilla trim patterns (and `_leggings` variants) for the 16 Modern Foundry trim materials.
- Replaced `src/main/resources/assets/minecraft/atlases/blocks.json`, previously a 3-source subset, with the full provider output. It adds Modern Foundry trim permutations for the armor item trim textures and the goggles and wings trims, vanilla material permutations for the goggles and wings trims, the `modernfoundry:shield_banner_to_modifier` banner source, and the untinted armor trim fallbacks.

**Steps Taken**
- Confirmed the trim material data (`asset_name` `modernfoundry_<material>`) and all 16 palette textures already ship, and found no `armor_trims` atlas, which is where vanilla's armor renderer and `TrimArmorTextureSupplier` look up worn trims. The item icon looked correct only because `item_model_index` 0.9 reuses vanilla's lapis icon override.
- Read `TinkerSpriteSourceProvider.addSources()` (excluded from compilation with the other data providers) and generated both atlas files from it. Confirmed the custom sprite source type is registered in `ToolClientEvents` and that the goggles and wings trim textures exist.
- Reloaded resources (F3+T) in the running dev client: the `armor_trims` atlas grew from 1024x1024 to 2048x1024, and no sprite source or missing-texture errors were logged.

**Architecture / Module Ownership**
- Relevant class/module change: client atlas definitions only; no Java changes.
- Owning module/system: armor trim rendering (vanilla armor layer, `TrimArmorTextureSupplier`, `TrimModifierModel`).
- Existing logic reused or extracted: existing palette textures and the registered `shield_banner_to_modifier` sprite source.
- Net line change: one new atlas file and 77 added lines in `blocks.json`, plus required documentation entries.
- New files: `src/main/resources/assets/minecraft/atlases/armor_trims.json`.
- Build files updated: none.

**Rationale / Tradeoffs**
- Kept the atlases in `src/main/resources`, where the existing `blocks.json` lived, to avoid shipping two copies of the same path.

**Build / Validation**
- Production build: `sh ./gradlew build --console=plain` passed with Temurin 21, including tests.
- Manual validation: after an F3+T reload, the user confirmed the smithing table preview shows the cobalt trim on an iron chestplate instead of a missing texture.
- Tests created or run: no new tests; the existing suite ran as part of `build`.

## 2026-10-09 - In-game validation of the vanilla tag restoration

**Prompt / Task**
- Record the in-game testing of the tag, atlas, and arrow changes on `fix/mattock-slime-logs` before review.

**What Changed**
- Documentation only.

**Steps Taken**
- Ran `runClient` on the branch. The user tested in-game and shared screenshots, which were reviewed for each result.

**Architecture / Module Ownership**
- Relevant class/module change: none.
- Owning module/system: n/a.
- Existing logic reused or extracted: n/a.
- Net line change: this entry only.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Recorded as a separate entry so the open PR isn't force-pushed again.

**Build / Validation**
- Confirmed in-game, in addition to the results recorded in earlier entries:
  - A Modern Foundry pickaxe drops 4 amethyst shards from a cluster (`cluster_max_harvestables`).
  - Four skyroot planks craft a crafting table (`planks`).
  - A greenheart fence connects to an oak fence (`wooden_fences`, `fences`).
  - Seven greenheart slabs craft a composter (`wooden_slabs`).
  - A furnace refuses slime wood in the fuel slot (`non_flammable_wood`).
  - Fire on soul glass burns as soul fire (`soul_fire_base_blocks`).
  - A decorated pot broken with a Modern Foundry pickaxe shatters, and one broken by hand drops whole (`breaks_decorated_pots` through the tool type tags).
  - An iron chestplate trimmed with a cobalt ingot shows the trim on the smithing table preview (`trim_materials` and the `armor_trims` atlas).
- Not tested in-game: damage type behaviour; `impermeable`, `soul_speed_blocks`, `strider_warm_blocks`, `dragon_immune`, `freeze_immune_wearables`, and `enderman_holdable`; slime plant tags; the remaining wood tags (doors, trapdoors, buttons, pressure plates, signs).
- Tests created or run: none for this entry.

## 2026-10-09 - Verify Tree Physics roots tag in-game

**Prompt / Task**
- Confirm that `treephysics:roots` actually makes slime trees fall with Tree Physics installed.

**What Changed**
- Documentation only. No repository files changed for the test setup.

**Steps Taken**
- Downloaded Tree Physics `neoforge-2.4` and Sable `2.0.5+mc1.21.1` (Tree Physics requires Sable `[2.0.2, 3.0.0)`) from Modrinth into the gitignored `run/mods`, checking both against Modrinth's SHA-512 hashes.
- Launched `runClient`. Both mods loaded, along with Sable's embedded Veil, Sable Companion, and Rapier library. The only warnings were Tree Physics' optional mixins for absent mods. No tag-loading errors.

**Architecture / Module Ownership**
- Relevant class/module change: none.
- Owning module/system: Tree Physics integration.
- Existing logic reused or extracted: n/a.
- Net line change: this entry only.
- New files: none in the repository.
- Build files updated: none.

**Rationale / Tradeoffs**
- Verified before keeping the tag, because it is the only change in this branch that adds new compatibility rather than restoring a provider-declared tag.

**Build / Validation**
- Manual validation: the user chopped a bone-mealed oak, which fell (control), and a skyroot tree, which fell with its slime leaves. As expected with Tree Physics' default `remove_rooted_dirt`, the block under the felled skyroot trunk became dirt.
- Tests created or run: none.

## 2026-10-09 - Remove Tree Physics roots tag from this branch

**Prompt / Task**
- The user decided Tree Physics support doesn't belong in a PR that restores provider-declared tags, and asked to pull it out.

**What Changed**
- Deleted `src/generated/resources/data/treephysics/tags/block/roots.json`.
- Removed the unreleased "Added Tree Physics support for slime trees" changelog entry, which no longer describes anything this branch ships.

**Steps Taken**
- Removed the file and the changelog entry. The earlier tracelog entries for adding and verifying the tag are kept as history.

**Architecture / Module Ownership**
- Relevant class/module change: generated data only.
- Owning module/system: Tree Physics integration (removed).
- Existing logic reused or extracted: n/a.
- Net line change: -1 file, -2 changelog lines.
- New files: none.
- Build files updated: none.

**Rationale / Tradeoffs**
- Every other change in this branch restores something the tag and sprite source providers already declare, or fixes a bug. The roots tag was new compatibility for another mod. In-game testing showed it works, so it can be offered separately: as optional entries in Tree Physics' own `roots` tag, as a data-only add-on mod, or as a datapack. The `minecraft:logs` and `minecraft:leaves` tags it relies on stay in this branch.

**Build / Validation**
- Production build: `sh ./gradlew build --console=plain` passed, including tests.
- Manual validation: not needed; the remaining tags were tested earlier.
- Tests created or run: none.

## 2026-10-10 - Bump to 4.1.8 for the Create: Gears and Gardens beta

**Prompt / Task**
- Build 4.1.8 and swap it into the Create: Gears and Gardens modpack.

**What Changed**
- `mod_version` 4.1.7 → 4.1.8 in `gradle.properties`, so the build that carries the 2026-10-09 tag, arrow, and trim fixes doesn't share a version number with the earlier 4.1.7 jar.

**Steps Taken**
- Bumped `mod_version`, ran the Gradle build, and inspected the jar's `neoforge.mods.toml` version, `data/minecraft` tags, `armor_trims` atlas, and absence of Tree Physics data.
- Replaced the 4.1.7 jar in the Prism instance and the beta `.mrpack` with the 4.1.8 jar.

**Architecture / Module Ownership**
- Relevant class/module change: none; version property only.
- Owning module/system: build configuration.
- Existing logic reused or extracted: n/a.
- Net line change: 1 property changed.
- New files: none.
- Build files updated: `gradle.properties`.

**Rationale / Tradeoffs**
- Built from `fix/mattock-slime-logs`, which is not yet merged into `Neo/1.21.1`.

**Build / Validation**
- Production build: `sh ./gradlew build --console=plain` passed.
- Exact artifact verified: `build/libs/ModernFoundry-1.21.1-4.1.8-NeoForge.jar`; SHA-256 `dd521e890c39bc1a78b5a4c2fa2878fd6f2ec9f12de9ca63e76e29fdf7470ae9`.
- Manual validation: none in-game for 4.1.8 itself.
- Tests created or run: none (`testJunit` reported NO-SOURCE).

## 2026-11-28 - Drop table and smeltery inventories when blocks are broken

**Prompt / Task**
- Fix items disappearing when a crafting table with items in its inventory is broken in a modpack. `TASK.md` was empty, so the user request defined the scope.

**What Changed**
- Added `DroppingInventoryBlock`, which looks up the item capability with the old block state and block entity during `onRemove`.
- `TableBlock`, `ControllerBlock`, `CastingTankBlock`, and `SearedDuctBlock` now extend it.
- Removed `ChestBlock.onRemove`, now covered by the base class; its `dropInventoryItems` override (including the `dropsItems` flag) is kept.

**Steps Taken**
- Disassembled Hilt's `InventoryBlock` (identical bytecode in the 1.12, 1.13, and 1.14 jars) and NeoForge 21.1.250's `BlockCapability` and `LevelChunk`.
- Root cause: `LevelChunk.setBlockState` writes the new state before calling `onRemove`. Hilt calls `level.getCapability(..., pos, null)`, which resolves providers from the new state (air) and returns `null`.
- Checked item capability registrations and the affected blocks' loot tables.

**Architecture / Module Ownership**
- Relevant class/module change: new `shared/block/DroppingInventoryBlock`; four superclass changes.
- Owning module/system: shared inventory blocks (tables and smeltery).
- Existing logic reused or extracted: Hilt's `dropInventoryItems` and the registered NeoForge item capabilities.
- Net line change: 5 files edited (+7/-19) plus the new class.
- New files: `src/main/java/modernmods/modernfoundry/shared/block/DroppingInventoryBlock.java`.
- Build files updated: none.

**Rationale / Tradeoffs**
- The defect is in Hilt, whose jar in `libs/` is read-only. The mod-side override covers Modern Foundry blocks; fixing Hilt's lookup upstream is still recommended. Dropping empties the stacks, so a fixed Hilt would not drop them a second time.

**Build / Validation**
- Production build: `sh gradlew build` passed with `-Pneogradle.subsystems.decompiler.maxMemory=3g -Pneogradle.subsystems.decompiler.maxThreads=2`. The first attempt, without them, failed when the kernel OOM killer stopped the decompiler.
- Tests created or run: a temporary headless GameTest (`runGameTestServer`) filled and broke 16 blocks: 6 tables/anvils, 3 chests, 3 casting tables/basins, casting tank, melter, heater, and duct. All dropped every inserted item, with no copy found in the dropped block item. With the new drop call disabled, all 16 dropped zero (chests included only because their own handler had been removed). The test, its structure, and the temporary run configuration were removed afterwards. `testJunit` reported NO-SOURCE.
- Not covered: smeltery and foundry controllers (no item slots without a formed structure), breaking by a player or explosion, and manual client or modpack validation.
