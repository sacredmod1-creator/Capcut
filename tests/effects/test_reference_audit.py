import collections
import json
import pathlib
import unittest
ROOT = pathlib.Path(__file__).resolve().parents[2]
class Audit(unittest.TestCase):
    def test_complete_reference_inventory_and_claims(self):
        rows = json.loads((ROOT / "docs/exomotion-reference-audit-1.0.8.json").read_text())["entries"]
        ids = json.loads((ROOT / "docs/studio-1.0.8-new-effect-ids.json").read_text())
        self.assertEqual(len(rows), 251)
        self.assertEqual(sum(x["public_documented"] for x in rows), 196)
        statuses = collections.Counter(x["status"] for x in rows)
        self.assertEqual(statuses, {"needs-semantic-review": 210, "name-match-only": 29, "host-rendered-independent-family-not-equivalence": 12})
        self.assertEqual({x["new_candidate_native_id"] for x in rows if "new_candidate_native_id" in x}, set(ids))
        for row in rows:
            for id_ in row["matching_name_native_ids"] + ([row["new_candidate_native_id"]] if "new_candidate_native_id" in row else []):
                self.assertTrue((ROOT / "src/crates/concat-effects/packages" / id_ / "effect.toml").is_file())
if __name__ == "__main__":
    unittest.main()
