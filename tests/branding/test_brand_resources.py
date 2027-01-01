#!/usr/bin/env python3
"""Static native branding contract; no Android/emulator dependencies."""
# SPDX-License-Identifier: AGPL-3.0-or-later
from pathlib import Path
import re, math, unittest
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[2]
APP=ROOT/"src/crates/capcraft-android/android/app"
MAIN=APP/"src/main"
RES=MAIN/"res"
JAVA=MAIN/"java/io/github/artcraftandroid/capcraft"
NS="{http://schemas.android.com/apk/res/android}"
def parse(name):
    return ET.parse(RES/name).getroot()
def points(d):
    tokens=re.findall(r"[A-Za-z]|[-+]?(?:\d+\.\d*|\.\d+|\d+)",d)
    at=0;cur=(0.,0.);start=cur
    while at<len(tokens):
        cmd=tokens[at];at+=1
        if cmd=="Z":
            cur=start;yield cur;continue
        n={"M":2,"L":2,"C":6,"Q":4}[cmd]
        nums=list(map(float,tokens[at:at+n]));at+=n
        target=tuple(nums[-2:])
        if cmd=="M":start=target
        elif cmd in ("Q","C"):
            control=[cur]+[tuple(nums[i:i+2]) for i in range(0,n,2)]
            for i in range(401):
                t=i/400;v=control
                while len(v)>1:v=[((1-t)*a[0]+t*b[0],(1-t)*a[1]+t*b[1]) for a,b in zip(v,v[1:])]
                yield v[0]
        yield target;cur=target
class Brand(unittest.TestCase):
    def test_all_xml_is_valid_and_references_exist(self):
        for p in RES.rglob("*.xml"):ET.parse(p)
        legacy=parse("mipmap-anydpi/ic_launcher.xml")
        self.assertEqual({e.tag for e in legacy},{"background","foreground"})
        icon=parse("mipmap-anydpi-v33/ic_launcher.xml")
        expected={"background":"ic_launcher_background","foreground":"ic_launcher_foreground","monochrome":"ic_launcher_monochrome"}
        self.assertEqual({e.tag:e.get(NS+"drawable") for e in icon},{k:"@drawable/"+v for k,v in expected.items()})
        for v in expected.values():self.assertTrue((RES/"drawable"/(v+".xml")).is_file())
    def test_adaptive_icon_safe_circle(self):
        m=parse("drawable/ic_launcher_foreground.xml");self.assertEqual(m.get(NS+"viewportWidth"),"108")
        safe=0.0
        for p in m.findall("path"):
            for x,y in points(p.get(NS+"pathData")):safe=max(safe,math.hypot(x-54,y-54))
        self.assertLessEqual(safe,33.0)
        print("Maximum sampled foreground radius",round(safe,3),"dp; minimum safe margin",round(33-safe,3),"dp")
    def test_matching_mark_and_mono_silhouette(self):
        fg=parse("drawable/ic_launcher_foreground.xml");mark=parse("drawable/ic_emocut_mark.xml");mono=parse("drawable/ic_launcher_monochrome.xml")
        fgpaths=[p.get(NS+"pathData") for p in fg.findall("path")]
        group=mark.find("group")
        self.assertEqual(group.get(NS+"translateX"),"-18");self.assertEqual(group.get(NS+"translateY"),"-18")
        self.assertEqual([p.get(NS+"pathData") for p in group.findall("path")],fgpaths)
        self.assertEqual(len(mono.findall("path")),3)
        self.assertTrue(all(p.get(NS+"fillColor")=="#FFFFFFFF" and p.get(NS+"pathData") in fgpaths for p in mono.findall("path")))
    def test_startup_is_branded_dark_and_no_artificial_delay(self):
        legacy={e.get("name"):e.text for e in parse("values/themes.xml").find("style")}
        modern={e.get("name"):e.text for e in parse("values-v31/themes.xml").find("style")}
        self.assertEqual(legacy["android:windowBackground"],"@drawable/emocut_launch_window")
        self.assertEqual(modern["android:windowSplashScreenAnimatedIcon"],"@drawable/ic_launcher_foreground")
        self.assertEqual(modern["android:windowSplashScreenBackground"],"@color/emocut_launch_background")
        self.assertEqual(modern["android:windowSplashScreenIconBackgroundColor"],"@color/emocut_launch_background")
        for theme in (legacy,modern):self.assertEqual(theme["android:windowLightStatusBar"],"false")
        self.assertEqual(parse("values/colors.xml").find("color").text,"#101214")
        self.assertNotIn("windowSplashScreenAnimationDuration",str(modern))
        text=(JAVA/"MainActivity.kt").read_text()
        self.assertIn("R.drawable.ic_emocut_mark",text)
        self.assertIn("app.engine.await()",text)
        self.assertNotIn("delay(",text)
        self.assertIn("window.setBackgroundDrawableResource",text)
    def test_permanent_app_identity_and_in_app_mark_wired(self):
        strings=parse("values/strings.xml")
        self.assertEqual(next(e.text for e in strings if e.get("name")=="app_name"),"EmoCut Studio")
        self.assertIn('applicationId = "org.emocut.motion"',(APP/"build.gradle.kts").read_text())
        gradle=(APP/"build.gradle.kts").read_text()
        self.assertNotIn("applicationIdSuffix", gradle)
        self.assertIn("isDebuggable = false", gradle)
        self.assertIn('STUDIO_PACKAGE = "org.emocut.motion"',(JAVA/"update/UpdateManifest.kt").read_text())
        manifest=ET.parse(MAIN/"AndroidManifest.xml").getroot().find("application")
        self.assertEqual(manifest.get(NS+"icon"),"@mipmap/ic_launcher")
        self.assertEqual(manifest.get(NS+"roundIcon"),"@mipmap/ic_launcher")
        home=(JAVA/"ui/home/HomeScreen.kt").read_text()
        self.assertGreaterEqual(home.count("R.drawable.ic_emocut_mark"),1)
        self.assertIn('Text(stringResource(R.string.app_name), style = ink(12f, FontWeight.Bold, HomePalette.HeroCaption))',home)
if __name__=="__main__":unittest.main()
