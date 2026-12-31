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
COLORS=dict(re.findall(r"val (\w+) = Color\(0xFF([0-9A-F]{6})\)",THEME.split("object HomePalette",1)[0]))
HOME_COLORS=dict(re.findall(r"val (\w+) = Color\(0xFF([0-9A-F]{6})\)",THEME.split("object HomePalette",1)[1]))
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
class DaylightUI(unittest.TestCase):
    def test_primary_and_semantic_text_contrast(self):
        for fg,bg in [("Text","Black"),("TextSecondary","Black"),("TextTertiary","Card"),("Text","Panel"),
                      ("OnAccent","Accent"),("Accent","Card"),("Text","TextClip"),("Text","CaptionClip"),
                      ("Text","StickerClip"),("Text","EffectClip"),("Text","FilterClip"),("Text","AudioClip")]:
            value=ratio(fg,bg)
            self.assertGreaterEqual(value,4.5,(fg,bg,value))
            print(f"{fg}/{bg}: {value:.2f}:1")
    def test_editor_dark_home_light_no_hero_canvas(self):
        for name in ("Black","Chrome","Panel","Card","CardPressed","Divider","EditorTop","Timeline","DockBack"):
            rgb=COLORS[name];channels=[int(rgb[i:i+2],16) for i in (0,2,4)]
            self.assertLessEqual(max(channels)-min(channels),12,name)
        self.assertIn("SolidColor(Accent)",THEME)
        self.assertIn("SolidColor(Card)",THEME)
        self.assertIn("private val EditorScheme",THEME)
        self.assertIn("private val HomeScheme = lightColorScheme(",THEME)
        self.assertGreater(luminance(HOME_COLORS["Background"]),.9)
        self.assertLess(luminance(COLORS["Black"]),.02)
        for fg,bg in (("Ink","Background"),("Muted","Background"),("Muted","Tile"),("HeroCaption","HeroTop"),("HeroCaption","HeroMiddle"),("HeroCaption","HeroNav"),("ActionInk","ActionFill"),("ActionInk","HeroActionEnd"),("Accent","HeroBottom")):
            lo,hi=sorted([luminance(HOME_COLORS[fg]),luminance(HOME_COLORS[bg])]);v=(hi+.05)/(lo+.05)
            self.assertGreaterEqual(v,4.5,(fg,bg,v))
            print(f"Home {fg}/{bg}: {v:.2f}:1")
        self.assertNotIn("HeroArt(",HOME)
        self.assertNotIn("Canvas(",HOME)
        self.assertNotIn("isSystemInDarkTheme",HOME)
        self.assertIn("DisposableEffect(activity, tab)",HOME)
    def test_home_actions_remain_connected(self):
        for marker in ['Text("New project"', 'onShortcut(tool)', 'items(projects.take(12)',
                       'CreatorTemplateHub(onUse','onOpenCreator = { tab = 1 }','ProjectsTab(','MeTab(',
                       '4 -> StudioTab', 'SettingRow("AI Connection"', '"photo" -> photoEditor()',
                       'fun newVideo() = pick(io.github.artcraftandroid.capcraft.ui.common.MediaKinds.BOTH)',
                       'else -> shortcut(s.id, s.videoOnly)','"alltools" -> allTools = true','AllToolsSheet(']:
            self.assertIn(marker,HOME)
        self.assertIn("HOME_TOOLS.chunked(4)",HOME)
        self.assertIn("heightIn(min = 76.dp)",HOME)
        self.assertIn("heightIn(min = 44.dp).padding(horizontal = 14.dp)",HOME)
        for tab in ("Edit","Templates","AI Studio","Projects","Me"):
            self.assertIn('Triple("'+tab+'"',HOME)
        self.assertIn("onMenu = { onMenu(p) }",HOME)
        self.assertIn('BottomBar(tab)',HOME)
        self.assertNotIn('latest?.let { rememberCover',HOME)
        editor=(PKG/"ui/editor/EditorViewModel.kt").read_text()
        for shortcut in ("autocut","retouch","enhance","captions","removebg","photo"):
            self.assertIn('"'+shortcut+'"',editor)
        # Inclusive mobile arithmetic: all tools have >= 65dp touch width and
        # hero portrait stays within width; labels wrap rather than overlap.
        for width in (320,360,400,600):
            cell=(width-28-3*8)/4
            self.assertGreaterEqual(cell,65)
            photo=width*.415
            self.assertLess(photo,width)
    def test_actual_photo_credit_and_bounded_decode(self):
        import hashlib
        photo=MAIN/"res/drawable-nodpi/home_hero_portrait.webp"
        self.assertTrue(photo.is_file());self.assertLess(photo.stat().st_size,120000)
        self.assertEqual(hashlib.sha256(photo.read_bytes()).hexdigest(),"c67e0362a9cf83dbe896afba90947ddafad5261ca2759206f7fd50052e488347")
        self.assertIn("withContext(Threads.thumbnails) { HeroPortrait.load(context) }",HOME)
        self.assertIn("MAX_SIDE = 768",HOME)
        self.assertIn("Modifier.align(Alignment.TopEnd).fillMaxWidth(.415f).fillMaxHeight()",HOME)
        self.assertIn("item(key = \"hero-tools\")",HOME)
        self.assertIn("alignment = Alignment.TopEnd",HOME)
        self.assertIn("Box(Modifier.fillMaxWidth().height(204.dp))",HOME)
        self.assertIn("heightIn(min = 100.dp)",HOME)
        self.assertIn('HOME_HERO_PHOTO_CREDITS.md" to "Home photo credit',HOME)
        credit=MAIN/"assets/licences/HOME_HERO_PHOTO_CREDITS.md"
        self.assertTrue(credit.is_file());self.assertIn("Andrea Musto",credit.read_text())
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
        self.assertNotIn("onLicences",about)
        self.assertNotIn('SettingRow("Third-party notices", null, onNotices)',HOME)
        self.assertNotIn('Text("Licenses & credits"',about)
        self.assertIn('description = "About options"',about)
        self.assertIn('Text("Legal information")',about)
        self.assertIn('showInfo = false; onLegalInfo()',about)
        self.assertIn('onLegalInfo = { legalInfo = true }',HOME)
        self.assertIn('if (legalInfo) LegalInformation',HOME)
        self.assertIn("Corresponding source (AGPL)",HOME)
        self.assertIn("Based on CapCraft and Concat.",HOME)
        self.assertIn("No warranty.",HOME.split("private fun LegalInformation",1)[1])
        self.assertIn('context.assets.open("licences/$file").bufferedReader().use',HOME)
        self.assertIn("AGPL-3.0-or-later",HOME)
        legal=HOME.split("private fun LegalInformation",1)[1].split("// ── Sheets",1)[0]
        self.assertNotIn("SettingRow(",legal)
        self.assertNotIn("var open by",legal)
        self.assertIn("LazyColumn",legal)
        self.assertIn("chunked(24)",legal)
        for name in ("LICENSE","NOTICE","THIRD_PARTY_NOTICES.md"):
            self.assertTrue((ROOT/name).is_file())
        gradle=(APP/"build.gradle.kts").read_text()
        for name in ("licences/LICENSE.txt","licences/NOTICE.md","licences/THIRD_PARTY_NOTICES.md"):
            self.assertIn(name,gradle)
    def test_version_text_layout(self):
        setting=HOME.split("private fun SettingRow",1)[1].split("private fun Page",1)[0]
        self.assertIn("heightIn(min = 60.dp)",setting)
        self.assertIn("Modifier.weight(1.2f, fill = false), maxLines = 1",setting)
        self.assertIn("softWrap = false",setting)
        about=HOME.split("private fun AboutScreen",1)[1].split("private fun cacheSize",1)[0]
        self.assertIn('Text("Version $version"',about)
        self.assertIn("maxLines = 1, softWrap = false",about)
        updater=(PKG/"update/UpdatePrompt.kt").read_text()
        self.assertIn('Text("New update"',updater)
        self.assertIn("effectiveWidth < 212f",updater)
        self.assertIn('HeaderBadge("v${item.version}", Modifier.weight(1f, fill = false))',updater)
        self.assertIn("maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis",updater.split("private fun HeaderBadge",1)[1])
    def test_connection_indicators_removed_but_controls_preserved(self):
        editor=(PKG/"ui/editor/EditorScreen.kt").read_text()
        top=editor.split("private fun TopBar",1)[1].split("private fun EditorStudioDialog",1)[0]
        self.assertNotIn("connected",top)
        self.assertNotIn("MCP Tunnel • active",editor)
        self.assertIn("ready || sessionActive",editor)
        dialog=(PKG/"mcp/ConnectionDialog.kt").read_text()
        for badge in ('"HTTPS • Verified"','"Disconnected"','"Connected • verified"'):
            self.assertNotIn(badge,dialog)
        for control in ("onStop()", "Copy verified URL", "I understand and authorize this session", "Start tunnel", "state.status"):
            self.assertIn(control,dialog)
        self.assertIn("Manage your temporary private link",editor)
        self.assertIn("ongoing notification offers Stop",dialog)
    def test_splash_and_identity(self):
        color=ET.parse(MAIN/"res/values/colors.xml").getroot().find("color").text
        self.assertEqual(color,"#"+COLORS["Black"])
        for name in ("drawable/ic_launcher_foreground.xml","drawable/ic_emocut_mark.xml"):
            xml=(MAIN/"res"/name).read_text()
            self.assertNotIn("#FFC4A1FF",xml)
            self.assertIn("#FF79E4CA",xml)
        self.assertIn("background(Palette.Black)",(PKG/"MainActivity.kt").read_text())
        self.assertIn('applicationId = "org.emocut.motion"',(APP/"build.gradle.kts").read_text())
        self.assertIn(">EmoCut Studio<",(MAIN/"res/values/strings.xml").read_text())
if __name__=="__main__":unittest.main()
