# EmoCut Studio 0.0.8-beta.4

## Reported Android template screen overlap

The real beta.3 screenshots showed overlapping labels and controls and nearly black text on the dark background. Full-span lazy grid items placed multiple children at the same origin. Every full-span group now has one stacking Column and explicit dark-theme typography, contrast and vertical spacing. The adaptive grid displays actual creator covers or a clearly labelled schematic. The community connection field lives in a dialog, and there are distinct disconnected, empty, loading, connected and search states. The creator and fill-slot dialogs scroll. No fake public templates or default server. Four structural layout/contrast/narrow-width regression checks are included in host CI; physical device verification remains necessary.

## About and signing

Removed the GitHub navigation shortcut from About/Legal. A small Legal notices entry retains required notices and the selectable AGPL source offer; source code is also offered through the native MCP initialize response. Studio application ID is unchanged and code increases to 8042 for ARM64. The signing helper and CI stable-signing validation reject any certificate other than the already distributed Studio certificate. Unconfigured CI artifacts remain candidates, not installable updates to the stable-signed app.

## Visual catalog

Twenty additional independent packages: ten video effects (Film Perf, Tile Reveal, Star Glints, Dust Motes, Holo Ribbon, Etch Hatch, Facet Glass, Rolling Scan, Heat Haze, Rose Confetti), six transitions (Mosaic Reveal, Diagonal Slice, Shutter Slice, Water Drop Reveal, Prismatic Shift, Page Peel), and four color filters (Copper Dawn, Mint Editorial, Silver Rain, Rose Matte). Total 296 manifests: 114 video effects, 88 filters, 45 transitions and 49 audio. The actual WebGPU host rendered all twenty, with 50 phase-3 effect fixture probes and 30 transition/filter fixture probes passing. This is an independently implemented editor, not a copy of CapCut’s proprietary effects or backend, and no full CapCut parity claim is made. Native Android rendering remains to be tested on-device.

The template schema 2 allowlist now includes 179 regular native effects/filters and 45 transitions, synchronized from checked-in package manifests in the app, Python registry and Worker registry. The original schema 1 stays unchanged. Special tools, more than 16 knobs, arbitrary package IDs, arbitrary media paths and unsupported layers remain rejected. The synchronization script runs with `--check` in host CI.

Public reference families: [CapCut video effects](https://www.capcut.com/tools/video-effects), [CapCut transitions](https://www.capcut.com/tools/video-transitions), [CapCut filters](https://www.capcut.com/tools/video-filters), and [CapCut templates](https://www.capcut.com/help/use-and-export-templates-in-capcut). See the phase-3 audit for implementation and measured limits. The community service code exists but must be deployed to an authorized account before public sharing works.
