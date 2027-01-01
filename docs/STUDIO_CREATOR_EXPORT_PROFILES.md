# Creator export profiles

Studio’s Video export panel provides three one-tap configurations: **Quick share** (720p, 30 fps), **Short-form HD** (1080p, 30 fps), and **Smooth motion** (1080p, 60 fps). Each changes the existing export settings and clears manual bitrate so the native suggestion uses the new output dimensions and frame rate. The selected settings remain visible, and all existing resolution, frame-rate and bitrate controls still work. GIF and photo settings are unaffected.

The project canvas is never changed by a preset. A vertical 9:16 canvas gets a portrait-framing cue; other formats show the actual dimensions and instruct creators to choose the Canvas tool if they want a vertical edit. Higher target frame rate does not promise extra motion detail. Exports remain local until the user explicitly chooses existing Share controls.

Host tests validate the three setting combinations, manual settings, exact ratio tolerance and invalid dimensions. The emulator journey changes from 720p to 1080p and captures the actual selected settings. No physical-device performance, platform acceptance or guaranteed virality is claimed.
