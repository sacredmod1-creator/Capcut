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
