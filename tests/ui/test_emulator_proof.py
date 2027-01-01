#!/usr/bin/env python3
"""Host validation of screenshot proof gates, not a claim of Android execution."""
import importlib.util
import json
import tempfile
import unittest
import wave
import struct
import xml.etree.ElementTree as ET
from io import BytesIO
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[2]
def load(name,file):
    spec=importlib.util.spec_from_file_location(name,ROOT/"scripts"/file)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);return module
P=load("emulator_proof","emulator-proof.py")
ABI=load("emulator_abi","prepare-emulator-proof.py")

def image_bytes(im):
    b=BytesIO();im.save(b,format="PNG");return b.getvalue()

class ProofTests(unittest.TestCase):
    def test_patch_changes_exactly_two_abi_lines(self):
        text='unchanged\n'+ABI.OLD_IF+'\n  '+ABI.OLD_COPY+'\nunchanged'
        patched=ABI.patch(text)
        self.assertEqual(patched,'unchanged\n'+ABI.NEW_IF+'\n  '+ABI.NEW_COPY+'\nunchanged')
        with self.assertRaises(ValueError):ABI.patch(text+'\n'+ABI.OLD_IF)
        with self.assertRaises(ValueError):ABI.patch(patched)

    def test_accessibility_prefers_exact_app_node(self):
        r=ET.fromstring('''<hierarchy>
          <node package="com.android.launcher" text="New project" bounds="[10,10][100,100]" enabled="true"/>
          <node package="org.emocut.motion" text="Select New project to edit" bounds="[100,200][500,300]" enabled="true"/>
          <node package="org.emocut.motion" content-desc="New project" clickable="true" bounds="[50,60][200,150]" enabled="true"/>
          <node package="org.emocut.motion" text="New project" bounds="[10,20][90,80]" enabled="false"/>
        </hierarchy>''')
        self.assertEqual(P.find_node(r,"New project",True)[0],(50,60,200,150))
        self.assertIsNone(P.find_node(r,"missing"))
        self.assertIsNone(P.parse_bounds("[0,0][0,12]"))
        self.assertIsNone(P.parse_bounds("[0,0][2000,3000]"))

    def test_catalogue_search_box_uses_unique_blank_editable_node(self):
        tree='''<hierarchy><node package="org.emocut.motion" text="My presets" bounds="[313,1602][490,1645]"/><node package="org.emocut.motion" text="Recent" bounds="[553,1602][664,1645]"/><node package="org.emocut.motion" class="android.widget.EditText" text="" content-desc="" focusable="true" enabled="true" bounds="[121,1445][895,1571]"/></hierarchy>'''
        self.assertEqual(P.catalogue_search_box(ET.fromstring(tree)),(121,1445,895,1571))
        for bad in (tree.replace('My presets','Other panel'),tree.replace('focusable="true"','focusable="false"'),tree.replace('</hierarchy>','<node package="org.emocut.motion" class="android.widget.EditText" focusable="true" bounds="[10,10][100,100]"/></hierarchy>')):
            with self.assertRaises(P.ProofFailure):P.catalogue_search_box(ET.fromstring(bad))

    def test_actual_compose_shape_description_inside_clickable_parent(self):
        # Reduced form of the 1.0.7 actual device hierarchy, where the
        # content description is not itself the clickable node.
        tree = ET.fromstring("""<hierarchy><node package="org.emocut.motion" class="android.widget.EditText" text="Rounded Rectangle" clickable="true" bounds="[121,625][795,751]"/><node package="org.emocut.motion" class="android.view.View" clickable="true" bounds="[32,911][267,1146]"><node package="org.emocut.motion" class="android.view.View" content-desc="Rounded Rectangle" clickable="false" bounds="[32,911][267,1146]"/><node package="org.emocut.motion" class="android.widget.TextView" text="Rounded Rectangle" bounds="[40,1012][259,1138]"/></node></hierarchy>""")
        self.assertEqual(P.shape_tile_bounds(tree,"Rounded Rectangle"),(32,911,267,1146))
        tree[1].set("clickable","false")
        with self.assertRaises(P.ProofFailure):P.shape_tile_bounds(tree,"Rounded Rectangle")

    def test_png_validation_and_fixture_gate(self):
        with tempfile.TemporaryDirectory() as d:
            f=Path(d)/"original.png";P.fixture(f)
            poster=Image.open(f).convert("RGB")
            self.assertEqual(poster.size,(360,640))
            # Synthetic test of gate, *not* an actual Android screenshot.
            # Place fixture where the real editor preview would display it.
            present=Image.new("RGB",(P.SCREEN_W,P.SCREEN_H),(12,16,25))
            present.paste(poster.resize((620,1102)),(230,204))
            checked=P.png_image(image_bytes(present))
            self.assertTrue(P.fixture_visible(checked),P.preview_counts(checked))
            blank=Image.new("RGB",(P.SCREEN_W,P.SCREEN_H),"black")
            with self.assertRaises(P.ProofFailure):P.png_image(image_bytes(blank))
            self.assertFalse(P.fixture_visible(blank))
            with self.assertRaises(P.ProofFailure):P.png_image(b"fake png")
            with self.assertRaises(P.ProofFailure):P.png_image(image_bytes(poster))

    def test_media_store_preflight_requires_exact_committed_bytes_catalog(self):
        row="Row: 0 _id=1000000018, _display_name=EmoCut-Proof.png, _size=1234, mime_type=image/png, is_pending=0, volume_name=external_primary"
        self.assertEqual(P.fixture_row(row,1234,files=False),1000000018)
        files=row+", media_type=1, duration=NULL, bucket_id=15, bucket_display_name=EmoCut-Proof"
        self.assertEqual(P.fixture_row(files,1234,files=True),1000000018)
        for bad in (row.replace("is_pending=0","is_pending=1"),
                    row.replace("EmoCut-Proof.png","Other-EmoCut-Proof.png"),
                    row.replace("external_primary","internal"),row.replace("_size=1234","_size=1235"),
                    row+"\n"+row.replace("_id=1000000018","_id=1000000019")):
            self.assertIsNone(P.fixture_row(bad,1234,files=False))
        self.assertIsNone(P.fixture_row(files.replace("media_type=1","media_type=3"),1234,files=True))
        self.assertIsNone(P.fixture_row(row,1234,files=True))

    def test_picker_thumbnail_gate_accepts_only_visible_clickable_matching_tile(self):
        with tempfile.TemporaryDirectory() as d:
            fixture=Path(d)/"poster.png";P.fixture(fixture);poster=Image.open(fixture).convert("RGB")
            screen=Image.new("RGB",(P.SCREEN_W,P.SCREEN_H),(24,25,26))
            # emulate square center-crop used in gallery/system grid
            square=poster.crop((0,140,360,500)).resize((350,350))
            screen.paste(square,(15,420))
            pkg=P.SYSTEM_PICKERS[0]
            root=ET.Element("hierarchy")
            ET.SubElement(root,"node",package=pkg,bounds="[0,0][1080,2400]",clickable="true",enabled="true")
            ET.SubElement(root,"node",package=pkg,bounds="[15,420][365,770]",clickable="true",enabled="true")
            ET.SubElement(root,"node",package=pkg,bounds="[365,420][715,770]",clickable="true",enabled="true")
            hit=P.fixture_tile(root,screen,pkg)
            self.assertIsNotNone(hit)
            self.assertEqual(hit[0],(15,420,365,770))
            self.assertTrue(all(n>=100 for n in hit[1]))
            self.assertIsNone(P.fixture_tile(root,Image.new("RGB",screen.size,"black"),pkg))
            self.assertIsNone(P.fixture_tile(root,screen,P.PACKAGE))
            root[1].set("clickable","false")
            self.assertIsNone(P.fixture_tile(root,screen,pkg))

    def test_import_precedes_activity_and_system_fallback_does_not_replace_editor_pixel_gate(self):
        source=(ROOT/"scripts/emulator-proof.py").read_text()
        journey=source.split("    def run(self):")[-1]
        self.assertLess(journey.index("self.prepare_storage()"),journey.index("self.import_fixture()"))
        self.assertLess(journey.index("self.import_fixture()"),journey.index('self.shell("am","start"'))
        self.assertIn('self.shot("03-editor",["Export","Play"],180,needs_fixture=True)',journey)
        self.assertIn('"02-system-library-picker"',source)
        self.assertIn('route":"system-library"',source)
        self.assertIn('if self.native_photo(capture):return',source)
        self.assertIn('self.library_photo(capture)',source)

    def test_quiet_fixture_and_measurement_gate(self):
        with tempfile.TemporaryDirectory() as d:
            f=Path(d)/"quiet.wav";P.audio_fixture(f)
            with wave.open(str(f),"rb") as w:
                self.assertEqual((w.getnchannels(),w.getsampwidth(),w.getframerate(),w.getnframes()),(1,2,16000,128000))
                values=struct.unpack("<128000h",w.readframes(128000))
            self.assertTrue(all(x==0 for x in values[:16000]+values[48000:64000]+values[112000:]))
            self.assertGreater(max(values[16000:48000]),10000)
            self.assertGreater(max(values[64000:112000]),10000)
        def root(cut):
            node=ET.Element("hierarchy")
            for label in (cut,"Retained: 6.30s of 8.00s","1 internal quiet span(s)"):
                ET.SubElement(node,"node",package=P.PACKAGE,text=label)
            return node
        result=P.quiet_measurement(root("Start −0.85s   End −0.85s"))
        self.assertEqual(result["internal_pauses"],1)
        with self.assertRaises(P.ProofFailure):P.quiet_measurement(root("Start −0.00s   End −0.85s"))

    def test_proof_report_discloses_incomplete(self):
        with tempfile.TemporaryDirectory() as d:
            r=P.Runner("emulator-5554",Path(d),"demo-commit")
            r.failed="no fixture"
            r.write_report()
            result=json.loads((Path(d)/"proof-report.json").read_text())
            self.assertEqual(result["status"],"required proof incomplete")
            self.assertEqual(result["verified_screenshots"],[])
            self.assertTrue(result["not_arm64_physical_device"])

    def test_boot_uses_sdk_adb_path_and_has_bounded_diagnostics(self):
        source=(ROOT/".github/workflows/studio-emulator-proof.yml").read_text()
        self.assertIn('test -x "$ANDROID_HOME/platform-tools/adb"',source)
        self.assertIn('"$ANDROID_HOME/platform-tools" >> "$GITHUB_PATH"',source)
        boot=source.split("name: Boot real Android emulator")[1]
        self.assertIn('export PATH="$ANDROID_HOME/platform-tools:$PATH"',boot)
        self.assertLess(boot.index('adb version'),boot.index('adb get-state'))
        self.assertIn('timeout 10 adb shell getprop sys.boot_completed',boot)
        self.assertIn('tail -100 "$PROOF_DIR/diagnostics/emulator.log"',boot)

    def test_avd_creation_and_launch_share_explicit_registry(self):
        source=(ROOT/".github/workflows/studio-emulator-proof.yml").read_text()
        boot=source.split("name: Boot real Android emulator")[1]
        self.assertIn('export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"',boot)
        self.assertIn('--path "$ANDROID_AVD_HOME/EmoCutProof.avd"',boot)
        self.assertLess(boot.index('create avd'),boot.index('-list-avds'))
        self.assertLess(boot.index('grep -Fxq EmoCutProof'),boot.index('-avd EmoCutProof'))
        self.assertLess(boot.index('kill -0 "$emulator_pid"'),boot.index('adb get-state'))
        self.assertIn('deadline=$((SECONDS + 600))',boot)
        self.assertEqual(source.count('create avd'),1)

    def test_navigator_measurement_requires_real_frame_step(self):
        def root(*labels):
            n=ET.Element("hierarchy")
            for label in labels:ET.SubElement(n,"node",package=P.PACKAGE,text=label)
            return n
        second=root("Frame 2 of 90 • 30/1 fps","00:00:00.033 / 00:00:03.000")
        self.assertEqual(P.navigator_measurement(second)["position"],"00:00:00.033")
        actual=root("Frame 2 of 150 • 30.00 fps","00:00:00.033 / 00:00:05.000")
        self.assertEqual(P.navigator_measurement(actual)["position"],"00:00:00.033")
        with self.assertRaises(P.ProofFailure):
            P.navigator_measurement(root("Frame 2 of 150 • 30.00 fps","00:00:00.555 / 00:00:05.000"))
        with self.assertRaises(P.ProofFailure):
            P.navigator_measurement(root("Frame 1 of 90 • 30/1 fps","00:00:00.000 / 00:00:03.000"))
        with self.assertRaises(P.ProofFailure):
            P.navigator_measurement(root("Frame 2 of 90 • 30/1 fps","00:00:00.500 / 00:00:03.000"))
        self.assertEqual(P.navigator_clip_measurement(root("1 matching clips • scroll to browse",
            "Main • 00:00:00.000 → 00:00:03.000"))["matching_clips"],1)
        with self.assertRaises(P.ProofFailure):
            P.navigator_clip_measurement(root("0 matching clips • scroll to browse"))

    def test_license_measurement_requires_real_accessible_source_and_notices(self):
        def root(*labels):
            n=ET.Element("hierarchy")
            for label in labels:
                ET.SubElement(n,"node",package=P.PACKAGE,text=label,bounds="[0,0][1080,200]",enabled="true",
                              clickable="true" if label == "Get corresponding source" else "false")
            return n
        raw="Corresponding source: https://github.com/sacredmod1-creator/Capcut"
        branded=("EmoCut License","Included software notices","Licenses, credits and source access","EmoCut Studio license statement")
        copyright=("Software notices","Upstream copyright notices","Copyright (c) 2026 ArtCraft Team and the CapCraft contributors.\nConcat is copyright Jareer Abdullah and the Concat contributors.")
        source=("Get corresponding source", "Free access to the corresponding source (AGPL).")
        self.assertFalse(P.license_measurement(root(*branded))["raw_source_url_visible"])
        self.assertTrue(P.license_measurement(root(*source,*copyright),notices=True)["source_button_visible"])
        for damaged in (root(*branded,raw),root(*branded,copyright[-1]),root(*branded[:2])):
            with self.assertRaises(P.ProofFailure):P.license_measurement(damaged)
        for damaged in (root(*source,*copyright[:2]),root(*copyright),root(*source,*copyright,raw)):
            with self.assertRaises(P.ProofFailure):P.license_measurement(damaged,notices=True)
        inaccessible=root(*source,*copyright)
        next(e for e in inaccessible.iter("node") if e.get("text")==source[0]).set("clickable","false")
        with self.assertRaises(P.ProofFailure):P.license_measurement(inaccessible,notices=True)
        nested=root(*source,*copyright)
        child=next(e for e in nested.iter("node") if e.get("text")==source[0])
        child.set("clickable","false")
        child.set("bounds","[90,460][937,503]")
        nested.remove(child)
        row=ET.SubElement(nested,"node",package=P.PACKAGE,bounds="[53,413][1027,550]",enabled="true",clickable="true")
        row.append(child)
        self.assertTrue(P.license_measurement(nested,notices=True)["source_button_visible"])
        row.set("bounds","[0,0][90,100]")
        with self.assertRaises(P.ProofFailure):P.license_measurement(nested,notices=True)
        script=(ROOT/"scripts/emulator-proof.py").read_text()
        flow=script.split("    def license_proof(self):",1)[1].split("    def run(self):",1)[0]
        for step in ("Me","About EmoCut Studio","About options","EmoCut License","Included software notices"):
            self.assertIn('self.tap("'+step+'")',flow)
        self.assertIn('"15-emocut-license"',flow)
        self.assertIn('"16-software-notices"',flow)
        self.assertIn('"Get corresponding source"',flow)
        self.assertIn("self.license_proof()",script.split("    def run(self):",1)[1])

    def test_new_effect_proof_uses_real_search_and_apply(self):
        script=(ROOT/"scripts/emulator-proof.py").read_text()
        flow=script.split("    def new_effect_proof(self):",1)[1].split("    def license_proof(self):",1)[0]
        for step in ('self.fresh_feature_project()', 'self.choose_clip()', 'self.tap("Effects")', 'self.tap("Video effects")',
                     'self.type_catalogue_query("Procedural%sGrid%sOverlay", "1 result")', '"17-new-effect-search"',
                     'self.tap_catalogue_result("Procedural Grid Overlay")', '"18-new-effect-applied"', '"Save preset"'):
            self.assertIn(step,flow)
        self.assertIn("self.new_effect_proof()",script.split("    def run(self):",1)[1])

    def test_catalogue_result_excludes_duplicate_search_text(self):
        root=ET.Element("hierarchy")
        def node(parent,label,cls,bounds,clickable="false",focusable="false"):
            return ET.SubElement(parent,"node",package=P.PACKAGE,text=label,**{"class":cls},
                                 bounds=bounds,enabled="true",clickable=clickable,focusable=focusable)
        node(root,"My presets","android.widget.TextView","[30,40][400,90]")
        node(root,"Recent","android.widget.TextView","[420,40][750,90]")
        field=node(root,"Prism Gyroscope","android.widget.EditText","[121,625][795,751]","true","true")
        card=node(root,"","android.view.View","[32,956][267,1244]","true","true")
        label=node(card,"Prism Gyroscope","android.widget.TextView","[32,1207][267,1244]")
        self.assertEqual(P.catalogue_result_label(root,"Prism Gyroscope"),(32,1207,267,1244))
        card.set("clickable","false")
        with self.assertRaises(P.ProofFailure):P.catalogue_result_label(root,"Prism Gyroscope")
        card.set("clickable","true");card.set("bounds","[32,956][267,1100]")
        with self.assertRaises(P.ProofFailure):P.catalogue_result_label(root,"Prism Gyroscope")

    def test_motion_graph_proof_uses_real_editor_keys(self):
        script=(ROOT/"scripts/emulator-proof.py").read_text()
        flow=script.split("    def motion_graph_proof(self):",1)[1].split("    def license_proof",1)[0]
        for step in ('self.fresh_feature_project()', 'self.choose_clip()', 'self.tap("Add keyframe")',
                     'self.tap("Jump to time")', 'self.tap("Scale")', 'self.tap("Ease in-out")',
                     '"19-motion-graph-property"'):
            self.assertIn(step,flow)
        self.assertEqual(flow.count('self.tap("Add keyframe")'),2)
        self.assertIn("self.motion_graph_proof()",script.split("    def run(self):",1)[1])
    def test_shape_proof_uses_actual_native_shape_picker(self):
        script=(ROOT/"scripts/emulator-proof.py").read_text()
        flow=script.split("    def editable_shape_proof(self):",1)[1].split("    def license_proof",1)[0]
        for step in ('self.fresh_feature_project()', 'self.tap("Stickers")', '"Rounded%sRectangle"',
                     'shape_tile_bounds(root,"Rounded Rectangle")', 'self.tap("Style")',
                     '["Fill","Outline"]','"20-editable-shape-fill"','"21-editable-shape-outline"'):
            self.assertIn(step,flow)
        self.assertIn("self.editable_shape_proof()",script.split("    def run(self):",1)[1])
    def test_mcp_connection_ui_proof_local_fixture_only(self):
        script=(ROOT/"scripts/emulator-proof.py").read_text()
        flow=script.split("    def mcp_local_proof(self):",1)[1].split("    def license_proof",1)[0]
        for expected in ('self.fresh_feature_project()', 'self.tap("AI Studio")', 'self.tap("MCP Tunnel")',
                         'self.tap("Pinggy")', '"25-mcp-pinggy-choice"', 'self.tap("Cloudflare")', 'self.tap("Start local only")', 'self.tap("Stop")', '"24-mcp-stopped"'):
            self.assertIn(expected,flow)
        self.assertNotIn('self.tap("Start tunnel")',flow)
        self.assertNotIn('self.tap("Copy local-only URL")',flow)
        self.assertIn("self.mcp_local_proof()",script.split("    def run(self):",1)[1])
    def test_exact_source_version_and_proof_abi(self):
        stable="capcraft.version=1.0.0\ncapcraft.versionCode=1000099\n"
        beta="capcraft.version=0.0.8-beta.24\ncapcraft.versionCode=824\n"
        self.assertEqual(P.expected_version(stable),("1.0.0",10000993))
        self.assertEqual(P.expected_version(beta),("0.0.8-beta.24",8243))
        good="package: name='org.emocut.motion' versionCode='10000993' versionName='1.0.0' platformBuildVersionName='17'"
        self.assertEqual(P.verify_apk_version(stable,good)["version_name"],"1.0.0")
        for bad in (good.replace("10000993","10000992"),good.replace("1.0.0","0.0.8-beta.24")):
            with self.assertRaises(P.ProofFailure):P.verify_apk_version(stable,bad)
        with self.assertRaises(P.ProofFailure):P.expected_version(stable.replace("1000099","824"))
        with self.assertRaises(P.ProofFailure):P.expected_version(stable+stable)
        workflow=(ROOT/".github/workflows/studio-emulator-proof.yml").read_text()
        self.assertIn("android/gradle.properties",workflow)
        self.assertIn("proof.verify_apk_version",workflow)

    def test_workflow_uploads_only_proof_and_never_signing_secrets(self):
        source=(ROOT/".github/workflows/studio-emulator-proof.yml").read_text()
        self.assertIn("workflow_dispatch:",source)
        self.assertIn("system-images;android-35;google_apis;x86_64",source)
        self.assertIn("-Pcapcraft.abis=x86_64",source)
        self.assertIn("path: proof/",source)
        self.assertNotIn("secrets.",source)
        self.assertNotIn("actions/upload-artifact@v7\n        with:\n          path: dist",source)
        self.assertIn("prepare-emulator-proof.py",source)
        self.assertIn("apksigner",source)
        self.assertIn("Refusing to use stable signing key",source)
        self.assertIn("rm -f src/crates/capcraft-android/android/app/build/outputs/apk/debug/app-debug.apk",source)

if __name__=="__main__":unittest.main()
