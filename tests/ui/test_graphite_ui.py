#!/usr/bin/env python3
"""Source-level theme, layout, media-cache and legal accessibility regression checks."""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import re, unittest, xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[2]
APP=ROOT/"src/crates/capcraft-android/android/app"
MAIN=APP/"src/main";PKG=MAIN/"java/io/github/artcraftandroid/capcraft"
THEME=(PKG/"ui/Theme.kt").read_text()
HOME=(PKG/"ui/home/HomeScreen.kt").read_text()
COLORS=dict(re.findall(r"val (\w+) = Color\(0xFF([0-9A-F]{6})\)",THEME))
def luminance(h):
    x=[int(h[i:i+2],16)/255 for i in (0,2,4)]
    return sum((v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4)*f for v,f in zip(x,(.2126,.7152,.0722)))
def ratio(a,b):
    lo,hi=sorted([luminance(COLORS[a]),luminance(COLORS[b])])
    return (hi+.05)/(lo+.05)
def sample_size(w,h):
    n=1
    while max(w,h)>256*n and n<1<<24:n*=2
    return n
class GraphiteUI(unittest.TestCase):
    def test_primary_and_semantic_text_contrast(self):
        for fg,bg in [("Text","Black"),("TextSecondary","Black"),("TextTertiary","Card"),("Text","Panel"),
                      ("OnAccent","Accent"),("Accent","Card"),("Text","TextClip"),("Text","CaptionClip"),
                      ("Text","StickerClip"),("Text","EffectClip"),("Text","FilterClip"),("Text","AudioClip")]:
            value=ratio(fg,bg)
            self.assertGreaterEqual(value,4.5,(fg,bg,value))
            print(f"{fg}/{bg}: {value:.2f}:1")
    def test_graphite_surfaces_and_no_hero_canvas(self):
        for name in ("Black","Chrome","Panel","Card","CardPressed","Divider","EditorTop","Timeline","DockBack"):
            rgb=COLORS[name];channels=[int(rgb[i:i+2],16) for i in (0,2,4)]
            self.assertLessEqual(max(channels)-min(channels),12,name)
        self.assertIn("SolidColor(Accent)",THEME)
        self.assertIn("SolidColor(Card)",THEME)
        self.assertIn("private val GraphiteScheme",THEME)
        self.assertNotIn("HeroArt(",HOME)
        self.assertNotIn("Canvas(",HOME)
        self.assertNotIn("isSystemInDarkTheme",HOME)
        self.assertIn("DisposableEffect(activity)",HOME)
    def test_home_actions_remain_connected(self):
        for marker in ['CreateCard("New video"','CreateCard("Edit photo"','onShortcut(s)','items(projects.take(12)',
                       'CreatorTemplateHub(onUse','onOpenCreator = { tab = 1 }','ProjectsTab(','MeTab(','SettingRow("AI Connection"']:
            self.assertIn(marker,HOME)
        self.assertIn('heightIn(min = 96.dp)',HOME)
        self.assertIn('heightIn(min = 86.dp)',HOME)
        self.assertIn('BottomBar(tab)',HOME)
        self.assertNotIn('latest?.let { rememberCover',HOME)
    def test_bounded_off_thread_project_cover(self):
        self.assertIn("MAX_SIDE = 256",HOME)
        self.assertIn("8 shl 20",HOME)
        self.assertIn("inJustDecodeBounds = true",HOME)
        self.assertIn("while (longest.toLong() > MAX_SIDE.toLong() * sample",HOME)
        self.assertIn("withContext(Threads.thumbnails) { ProjectCoverCache.load(path, p.modifiedMs) }",HOME)
        self.assertIn("ProjectCoverCache.clear()",HOME)
        self.assertIn("remember(p.cover, p.modifiedMs)",HOME)
        self.assertIn("projects.orEmpty().filter(::isPhoto)",HOME)
        for w,h in [(3840,2160),(7680,4320),(1,32000),(32,32),(256,256),(257,256)]:
            n=sample_size(w,h)
            self.assertLessEqual(max(w,h)/n,256)
        original=3840//2*(2160//2)*4
        n=sample_size(3840,2160);bounded=3840//n*(2160//n)*4
        self.assertLess(bounded,original/32)
        print(f"Illustrative 3840×2160 cover: {original:,} B old half-size decode vs {bounded:,} B new sampled ARGB decode")
    def test_about_clean_and_required_notices_reachable(self):
        about=HOME.split("private fun AboutScreen",1)[1].split("private fun cacheSize",1)[0]
        self.assertNotIn("No warranty",about)
        self.assertNotIn("Independent open-source",about)
        self.assertNotIn("Legal notices",about)
        self.assertNotIn("onLegal",about)
        self.assertIn('SettingRow("Third-party notices", null, onNotices)',HOME)
        self.assertIn('onNotices = { licences = true }',HOME)
        self.assertIn('if (licences) LicencesScreen',HOME)
        self.assertIn("Corresponding source (AGPL)",HOME)
        self.assertIn("Based on CapCraft and Concat.",HOME)
        self.assertIn("No warranty.",HOME.split("private fun LicencesScreen",1)[1])
        self.assertIn('context.assets.open("licences/$file").bufferedReader().use',HOME)
        self.assertIn("AGPL-3.0-or-later",HOME)
        for name in ("LICENSE","NOTICE","THIRD_PARTY_NOTICES.md"):
            self.assertTrue((ROOT/name).is_file())
        gradle=(APP/"build.gradle.kts").read_text()
        for name in ("licences/LICENSE.txt","licences/NOTICE.md","licences/THIRD_PARTY_NOTICES.md"):
            self.assertIn(name,gradle)
    def test_splash_and_identity(self):
        color=ET.parse(MAIN/"res/values/colors.xml").getroot().find("color").text
        self.assertEqual(color,"#"+COLORS["Black"])
        for name in ("drawable/ic_launcher_foreground.xml","drawable/ic_emocut_mark.xml"):
            xml=(MAIN/"res"/name).read_text()
            self.assertNotIn("#FFC4A1FF",xml)
            self.assertIn("#FF79E4CA",xml)
        self.assertIn("background(Palette.Black)",(PKG/"MainActivity.kt").read_text())
        self.assertIn('applicationId = "io.github.sacredmod1creator.emocut.studio"',(APP/"build.gradle.kts").read_text())
        self.assertIn(">EmoCut Studio<",(MAIN/"res/values/strings.xml").read_text())
if __name__=="__main__":unittest.main()
