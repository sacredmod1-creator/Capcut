# Studio • Quick creates

The Templates screen opens to five bundled original offline starter edits. This is a creator workflow, not a promise of popularity or a live trending feed. Community and My templates remain intact as separate tabs. A configured community registry is loaded only when the user opens Community; starter templates never need it.

Each starter is generated with the existing strict schema-2 creator codec and uses its real FillTemplateDialog and template-to-editor launch path. It sets the 1080×1920 portrait canvas, 30fps, exact replaceable slot durations, installed effect/filter and transition IDs, and native scale keyframes. All imported clip audio is muted by the existing template semantics; no music, artist work, stock photos or video are bundled. The user supplies media and can add their own soundtrack. The source media of existing projects are not read, overwritten or uploaded. Original schematic cards show slot timing, not an app/video screenshot.

## Starter edits

- **Photo rhythm** — six slots, 5.0s. Fixed 120 BPM timing grid, small pulse and push-ins. Not automatic beat analysis or soundtrack synchronization.
- **Gaming highlight** — five slots, 6.5s. Setup, two short action cuts, impact and payoff.
- **Before / after** — two slots, 6.0s. Setup and a zoom reveal.
- **Mini vlog** — five slots, 11.0s. Opening, detail, activity, reaction, ending; warm color and gentle dissolves.
- **Cinematic story** — five slots, 12.0s. Hook, setup, turn, payoff and ending with filmic color and restrained motion.

Use Templates → Quick creates → Use template. Choose a photo/video for every numbered slot and create a new edit. Review the crop and framing of landscape sources on the portrait canvas; shorter videos hold their last frame. Add your own audio, adjust or remove any effects and export through the existing editor. The started project is independent from previously saved projects. To make a personal reusable template, use the existing creator flow. Bundled starter cards do not advertise Save, Publish or Report as if they were community items.

## Verification

- scripts/test-starter-templates-host.sh uses the pinned Kotlin/JSON compiler dependencies and actual production SlotTemplate codec to run recipe/command checks. The checked-in native fixture is produced from those exact commands, and test checks structural equality against that fixture. Python verifies all referenced native package IDs, kinds and parameter bounds plus the actual existing use route and offline UI structure.
- cargo test --manifest-path src/Cargo.toml -p concat-project --test starter_slot_roundtrip applies the generated Kotlin command fixture to the native project editor using independently generated replacement media metadata (stills and short/long video), native trim and batch commands. It verifies exact durations/start positions, transforms/keyframes, effects/transitions, muted clips and save/reopen. No licensed sample media or music.
- Android device media selection, preview shader rendering, performance and end-to-end export require Android CI/device testing. Host command/app model tests do not establish physical device render speed or visual output. No actual Android screenshot is fabricated.
