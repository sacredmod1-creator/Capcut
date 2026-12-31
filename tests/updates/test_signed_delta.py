import importlib.util,json,pathlib,tempfile,unittest,zipfile
ROOT=pathlib.Path(__file__).resolve().parents[2]
spec=importlib.util.spec_from_file_location("signed_delta",ROOT/"scripts/studio-signed-delta.py")
mod=importlib.util.module_from_spec(spec); spec.loader.exec_module(mod)
class DeltaTests(unittest.TestCase):
    def test_signed_bytes_roundtrip_and_tamper_rejection(self):
        with tempfile.TemporaryDirectory() as td:
            d=pathlib.Path(td); a=d/'candidate.apk'; b=d/'signed.apk'; p=d/'delta.json'; restored=d/'restored.apk'
            for f,comment in [(a,b'candidate'),(b,b'public signed bytes')]:
                with zipfile.ZipFile(f,'w') as z:
                    # ZIP fixtures exercise delta transport only, not APK signature validity.
                    z.writestr('assets/test.bin',bytes(range(256))*8192)
                    z.comment=comment
            mod.create(a,b,p); mod.restore(a,p,restored)
            self.assertEqual(restored.read_bytes(),b.read_bytes())
            self.assertLess(p.stat().st_size,10000)
            with self.assertRaisesRegex(ValueError,'source digest'): mod.restore(b,p,restored)
            doc=json.loads(p.read_text()); doc['target_sha256']='0'*64; p.write_text(json.dumps(doc))
            with self.assertRaisesRegex(ValueError,'target digest'): mod.restore(a,p,restored)
            doc['ops']=[{'offset':0,'length':10**9}];p.write_text(json.dumps(doc))
            with self.assertRaisesRegex(ValueError,'copy range'): mod.restore(a,p,restored)
if __name__=='__main__': unittest.main()
