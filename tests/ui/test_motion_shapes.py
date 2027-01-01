"""Source parity guard: normalized original geometry, its two renderers, and entry paths."""
from pathlib import Path
import json
import re
import subprocess
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
MODEL = ROOT / "src/crates/concat-project/src/model.rs"
HOST = ROOT / "src/crates/concat-host/src/titles.rs"
APP = ROOT / "src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft"
SPEC = json.loads((ROOT / "docs/motion-shapes.json").read_text())

class MotionShapesTest(unittest.TestCase):
    def test_geometry_generation_and_bounds(self):
        subprocess.run([sys.executable, str(ROOT / "scripts/generate-motion-shapes.py"), "--check"], check=True)
        self.assertEqual(len(SPEC), 12)
        self.assertEqual(len({s["id"] for s in SPEC}), 12)
        for shape in SPEC:
            self.assertEqual(shape["id"], shape["variant"].lower())
            self.assertTrue(all(0 < v <= 1 for v in shape["ratio"]))
            self.assertEqual(shape["path"][0][0], "M")
            self.assertEqual(shape["path"][-1][0], "Z")
            self.assertLessEqual(len(shape["path"]), 20)
            for command, *args in shape["path"]:
                self.assertEqual(len(args), {"M": 2, "L": 2, "C": 6, "Z": 0}[command])
                # Cubic control points may slightly exceed a normalized box;
                # original shapes here are within 0..1, with tiny float rounding.
                self.assertTrue(all(-1e-6 <= v <= 1+1e-6 for v in args), (shape["id"], args))

    def test_catalog_and_host_cover_every_shape(self):
        model = MODEL.read_text()
        native = dict(re.findall(r'ShapeKind::(\w+) => "(\w+)",', model))
        self.assertEqual(len(native), 23)
        found = dict(re.findall(r'ShapeKind::(\w+) => Figure::(\w+),', HOST.read_text()))
        self.assertEqual(found, {variant: variant for variant in native})
        for shape in SPEC:
            self.assertEqual(native[shape["variant"]], shape["id"])

    def test_native_ui_and_mcp_paths_are_consistent(self):
        ui = (APP / "ui/editor/panels/Stickers.kt").read_text()
        old = set(re.findall(r'figure = "(\w+)"', ui))
        expected = old | {s["id"] for s in SPEC}
        self.assertEqual(len(old), 11)
        self.assertEqual(len(expected), 23)
        self.assertIn("editableMotionShapes.map", ui)
        self.assertIn("vm.addShape(figure,", ui)
        self.assertIn('Shelf("Marks"', ui)
        self.assertIn("motionShapePath(figure, w, h)", ui)
        self.assertIn("contentDescription = s.label ?: s.words", ui)
        tools = (APP / "mcp/McpTools.kt").read_text()
        shapes = re.search(r'"shape" to enum\(([^)]*)\)', tools)
        self.assertIsNotNone(shapes)
        self.assertEqual(set(re.findall(r'"(\w+)"', shapes[1])), expected | {"rectangle"})
        bridge = (APP / "mcp/McpEditorBridge.kt").read_text()
        self.assertIn('if(it=="rectangle") "square" else it', bridge)
        self.assertIn("s.addShape(time(),duration,style.toString(),kind)", bridge)

if __name__ == "__main__":
    unittest.main()
