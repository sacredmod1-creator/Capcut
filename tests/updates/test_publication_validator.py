"""Regression for Android SDK signer output formats; synthetic text is parser-only.
Actual publisher must run apksigner successfully before passing its output here."""
import hashlib,json,pathlib,subprocess,sys,tempfile,unittest
ROOT=pathlib.Path(__file__).resolve().parents[2]
SCRIPT=ROOT/'scripts/validate-studio-publication.py'
CERT='9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d'
class PublicationTests(unittest.TestCase):
 def test_signer_formats_package_and_downgrade(self):
  with tempfile.TemporaryDirectory() as td:
   p=pathlib.Path(td); apk=p/'a.apk'; apk.write_bytes(b'parser fixture'); h=hashlib.sha256(apk.read_bytes()).hexdigest()
   receipt={'schema':1,'runId':1,'headSha':'a'*40,'artifactName':'EmoCut-Studio-0.0.8-beta.15-ARM64-CI-CANDIDATE-DO-NOT-INSTALL'}
   manifest={'schema':1,'package':'org.emocut.motion','abi':'arm64-v8a','certificateSha256':CERT,'versionName':'0.0.8-beta.15','versionCode':8152,'size':apk.stat().st_size,'sha256':h,'url':'https://github.com/sacredmod1-creator/Capcut/releases/download/emocut-v0.0.8-beta.15/EmoCut-Studio-0.0.8-beta.15-Signed.apk','notes':'Fixture'}
   delta={'target_sha256':h,'target_size':apk.stat().st_size,'source_sha256':'b'*64}
   for name,x in [('receipt',receipt),('manifest',manifest),('delta',delta)]: (p/name).write_text(json.dumps(x))
   badging="package: name='org.emocut.motion' versionCode='8152' versionName='0.0.8-beta.15'\nnative-code: 'arm64-v8a'\n"
   def run(signers,bad=badging,previous=None):
    (p/'signers').write_text(signers);(p/'badging').write_text(bad)
    cmd=[sys.executable,str(SCRIPT),str(p/'receipt'),str(p/'manifest'),str(p/'delta'),'--apk',str(apk),'--signers',str(p/'signers'),'--badging',str(p/'badging')]
    if previous: cmd+=['--previous-tag',previous]
    return subprocess.run(cmd,capture_output=True).returncode
   self.assertEqual(run(f'Signer #1 certificate SHA-256 digest: {CERT}'),0)
   current=f'V2 Signer: certificate SHA-256 digest: {CERT}\nV3 Signer: certificate SHA-256 digest: {CERT}\n'
   self.assertEqual(run(current),0)
   self.assertNotEqual(run(current+f'V3 Signer: certificate SHA-256 digest: {"0"*64}\n'),0)
   self.assertNotEqual(run('No certificate printed'),0)
   self.assertNotEqual(run(current,badging+'application-debuggable\n'),0)
   self.assertNotEqual(run(current,badging.replace('org.emocut.motion','old.package')),0)
   self.assertNotEqual(run(current,previous='emocut-v0.0.8-beta.15'),0)
   self.assertEqual(run(current,previous='emocut-v0.0.8-beta.14'),0)
 def test_stable_upgrade_and_manifest_parity(self):
  with tempfile.TemporaryDirectory() as td:
   p=pathlib.Path(td); h='a'*64
   root='https://github.com/sacredmod1-creator/Capcut/releases/download/'
   def run(v,code,previous=None,size=100,notes='Fixture',schema=1):
    receipt={'schema':1,'runId':1,'headSha':'b'*40,'artifactName':f'EmoCut-Studio-{v}-ARM64-CI-CANDIDATE-DO-NOT-INSTALL'}
    manifest={'schema':schema,'package':'org.emocut.motion','abi':'arm64-v8a','certificateSha256':CERT,'versionName':v,'versionCode':code,'size':size,'sha256':h,'url':root+f'emocut-v{v}/EmoCut-Studio-{v}-Signed.apk','notes':notes}
    delta={'target_sha256':h,'target_size':size,'source_sha256':'c'*64}
    for name,x in [('receipt',receipt),('manifest',manifest),('delta',delta)]: (p/name).write_text(json.dumps(x))
    cmd=[sys.executable,str(SCRIPT),str(p/'receipt'),str(p/'manifest'),str(p/'delta')]
    if previous: cmd+=['--previous-tag',previous]
    return subprocess.run(cmd,capture_output=True).returncode
   self.assertEqual(run('1.0.0',10000992,'emocut-v0.0.8-beta.24'),0)
   self.assertNotEqual(run('0.0.8-beta.24',8242,'emocut-v1.0.0'),0)
   self.assertNotEqual(run('1.0.0',10000992,'emocut-v1.0.0'),0)
   self.assertEqual(run('1.0.1',10001992,'emocut-v1.0.0'),0)
   self.assertNotEqual(run('1.0.0-beta.99',10000992),0)
   self.assertEqual(run('1.0.0-beta.98',10000982),0)
   self.assertEqual(run('1.0.0-beta',10000012),0)
   self.assertNotEqual(run('1.0.0',8242),0)
   self.assertNotEqual(run('01.0.0',10000992),0)
   self.assertNotEqual(run('999.0.0',9990000992),0)
   self.assertNotEqual(run('1.0.0',10000992,size=250*1024*1024+1),0)
   self.assertNotEqual(run('1.0.0',10000992,notes='   '),0)
   self.assertNotEqual(run('1.0.0',10000992,notes='bad\r'),0)
   self.assertNotEqual(run('1.0.0',float(10000992)),0)
   self.assertNotEqual(run('1.0.0',10000992,schema=True),0)
if __name__=='__main__': unittest.main()
