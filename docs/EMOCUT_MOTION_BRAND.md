# EmoCut Studio Motion Flash

Original motion ribbon surrounds a moment-of-cut lightning flash. Midnight blue/plum, lavender, warm white and mint echo the editor palette. All logo artwork is vector, not copied from another editor. The app label and package identifier remain unchanged.

- Adaptive launcher: 108×108 foreground and background, foreground inside the common 66dp safe circle; dedicated white monochrome silhouette for Android themed icons. The launcher applies its own OEM mask and theme.
- Android 12+: native system splash uses the static matching brand icon and dark background in both light and dark OS modes. No rapidly flashing animation or artificial launch delay.
- Android 10/11: matching static layer-list starting window. Actual activity resets its background to the plain brand color; engine loading uses the compact motion mark, wordmark and a small progress indicator until initialization completes.
- Home header and About badge reuse the same path geometry with a tighter 72dp vector viewbox.

Run python tests/branding/test_brand_resources.py for XML references, adaptive-safe radius, path identity, splash and app identity checks. Run python scripts/preview-emocut-brand.py --out /tmp/brand-contact-sheet.png with Pillow and Inkscape to inspect the actual Android vector paths under representative circle, squircle, rounded-square, teardrop and tinted monochrome masks, plus static splash/loading layouts. Preview is an offline resource rendering, not a device screenshot. Physical Android launcher appearance, startup timing and Android resource compilation still need CI/device verification.
