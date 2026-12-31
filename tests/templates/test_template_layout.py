#!/usr/bin/env python3
"""Source-level regression for the photographed Compose grid overlap.
Not an emulator/screenshot test: guard the underlying lazy-grid layout contract.
"""
from pathlib import Path
import re, unittest

ROOT=Path(__file__).resolve().parents[2]
UI=ROOT/"src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft"
SRC=(UI/"templates/SlotTemplateHub.kt").read_text()
THEME=(UI/"ui/Theme.kt").read_text()

def luminance(color):
    channels=[int(color[i:i+2],16)/255 for i in (0,2,4)]
    linear=[x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in channels]
    return sum(x*y for x,y in zip(linear,(.2126,.7152,.0722)))

def contrast(a,b):
    x,y=sorted((luminance(a),luminance(b)),reverse=True)
    return (x+.05)/(y+.05)

class LayoutRegression(unittest.TestCase):
    def test_full_span_items_have_single_layout_root(self):
        # Each LazyVerticalGrid item positions siblings at the same origin;
        # every full-span page section must stack children in a layout.
        items=re.findall(r'item\(span=\{GridItemSpan\(maxLineSpan\)\}\)\{\s*(?://[^\n]*\n\s*)?(\w+)', SRC)
        self.assertGreaterEqual(len(items),4)
        self.assertTrue(all(i=="Column" for i in items),items)
        self.assertIn("GridCells.Adaptive(154.dp)",SRC)
        # Width 320dp: 28dp outer padding, 292dp usable, one 154dp+ column.
        # Width 360dp: 332dp usable, two columns of 161dp with 10dp gutter.
        for width,want in ((320,1),(360,2),(400,2)):
            self.assertEqual((width-28+10)//(154+10),want)
    def test_explicit_dark_palette_contrast(self):
        colors=dict(re.findall(r'val (\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)',THEME.split("object HomePalette",1)[0]))
        for fg,bg in (("Text","Black"),("TextSecondary","Black"),("Text","Card"),
                      ("TextSecondary","Card"),("OnAccent","Accent"),("Gold","Black"),("Mint","Black")):
            self.assertGreaterEqual(contrast(colors[fg],colors[bg]),4.5,(fg,bg))
        self.assertIn("style=Type.Title",SRC)
        self.assertIn("style=Type.Body",SRC)
        self.assertIn("color=if(enabled)MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant",SRC)
        home=dict(re.findall(r'val (\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)',THEME.split("object HomePalette",1)[1]))
        for fg,bg in (("Ink","Background"),("Muted","Background"),("Muted","Tile"),("Accent","Background")):
            self.assertGreaterEqual(contrast(home[fg],home[bg]),4.5,(fg,bg))
    def test_empty_and_connected_modes_are_distinct(self):
        for title in ("No community registry","No public templates yet","No matches in loaded templates","No saved templates","Loading creator templates…"):
            self.assertIn(title,SRC)
        self.assertIn("if(connection)AlertDialog",SRC)
        self.assertNotIn("Connected •",SRC)
        self.assertIn('TemplateOutline("Registry settings",::showConnection,enabled=!busy)',SRC)
        self.assertNotIn("OutlinedTextField(server,",SRC)
        self.assertIn("Search loaded templates",SRC)
    def test_dialogs_scroll_and_keep_explicit_theme(self):
        for name in ("CreatorTemplateHub","FillTemplateDialog"):
            self.assertRegex(SRC,rf'fun {name}\([^\n]+\)=CapCraftHomeTheme\{{')
        self.assertRegex(SRC,r'fun CreatorTemplateDialog\([^\n]+\)=CapCraftTheme\{')
        self.assertGreaterEqual(SRC.count("verticalScroll(rememberScrollState())"),4)
        self.assertIn('picks.count{it!=null}',SRC)
        self.assertIn('modifier=Modifier.weight(1f)',SRC)
        self.assertIn("containerColor=MaterialTheme.colorScheme.surface",SRC)

if __name__=="__main__":unittest.main()
