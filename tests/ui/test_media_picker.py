#!/usr/bin/env python3
"""Source regression checks for the real Android gallery picker."""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
S=(ROOT/'src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/ui/common/MediaPicker.kt').read_text()
class Gallery(unittest.TestCase):
    def test_compact_and_bounded(self):
        for token in ('GridCells.Fixed(3)','16 * 1024 * 1024','limitedParallelism(3)','CancellationSignal()','continuation.invokeOnCancellation','suspendCancellableCoroutine<Bitmap?>'):
            self.assertIn(token,S)
    def test_selection_and_permissions(self):
        for token in ('PickMultipleVisualMedia(50)','if(it.isNotEmpty()&&MediaPick.request===req)','PickerAction("Add (${validSelection.size})"','if((tabs[tab]=="Collage")!=(t=="Collage"))chosen.clear()','if (req.kinds != MediaKinds.IMAGE || req.onCollage != null)','if (req.kinds != MediaKinds.VIDEO || req.onCollage != null)'):
            self.assertIn(token,S)
    def test_dark_surface_and_restore(self):
        for token in ('PickerColor.Ink','previousStatus','previousNav'):
            self.assertIn(token,S)
        self.assertNotIn('Live Photos',S)
if __name__=='__main__':unittest.main()
