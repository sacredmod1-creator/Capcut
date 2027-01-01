#!/usr/bin/env python3
"""Optional Playwright render and UI checks, using synthetic stable metadata only."""
import json, os, subprocess, time
from pathlib import Path
from playwright.sync_api import sync_playwright

root = Path(__file__).resolve().parents[1]
pinned = json.loads((root/'lib/pinned-release.json').read_text())
port = 4319
output = Path(os.environ.get('EMOCUT_PROOF_DIR', str(root.parent / 'browser-proof')))
output.mkdir(parents=True, exist_ok=True)

def metadata(stable):
    r = {**pinned, 'status':'live' if stable else 'pinned',
         'channel':'stable' if stable or '-beta.' not in pinned['versionName'] else 'earlier',
         'notes':['Local fixture: stable metadata rendering test'] if stable else pinned['notes'].splitlines()[:3]}
    if stable:
        r.update(versionName='1.0.0', versionCode=10000992)
    r.pop('url', None)
    return r

server = subprocess.Popen(['node','tests/dev-server.js'],cwd=root,env={**os.environ,'PORT':str(port)},stdout=subprocess.DEVNULL)
try:
    time.sleep(1)
    with sync_playwright() as p:
        args = ['--no-sandbox','--disable-dev-shm-usage']
        opts = {'headless':True,'args':args}
        if os.environ.get('CHROMIUM_EXECUTABLE'):
            opts['executable_path'] = os.environ['CHROMIUM_EXECUTABLE']
        b = p.chromium.launch(**opts)
        for name,width,height,stable in [('mobile-pinned',390,844,False),('desktop-stable-FIXTURE',1440,1000,True),('small-pinned',320,800,False)]:
            page = b.new_page(viewport={'width':width,'height':height},device_scale_factor=1)
            errors = []
            page.on('pageerror',lambda e:errors.append(str(e)))
            page.route('**/api/latest',lambda route: route.fulfill(status=200,json=metadata(stable)))
            page.goto(f'http://127.0.0.1:{port}/',wait_until='networkidle')
            page.wait_for_function("document.getElementById('release-state').dataset.status!=='checking'")
            page.wait_for_function("!document.getElementById('android-gallery').hidden")
            assert page.locator('#screenshots figure').count()==6
            version = '1.0.0' if stable else pinned['versionName']
            stable_channel = '-beta.' not in version
            assert page.locator('#release-version').inner_text()==version
            assert page.locator('#release-channel').inner_text()==('STABLE RELEASE' if stable_channel else 'SIGNED RELEASE')
            assert page.evaluate('document.documentElement.scrollWidth-window.innerWidth')<=0
            page.locator('#install').scroll_into_view_if_needed()
            page.wait_for_timeout(200)
            assert page.locator('img').evaluate_all('(images)=>images.filter(i=>i.complete&&!i.naturalWidth).length')==0
            tag=page.locator('.capture-tag').first.inner_text()
            screenshot_version=json.loads((root/'public/screenshots.json').read_text())[0]['version']
            assert ('Historical capture' if screenshot_version!=version else 'Captured release') in tag
            assert not errors, errors
            page.locator('details summary').click()
            assert len(page.locator('#file-hash').inner_text())==64
            page.locator('details summary').click()
            page.locator('#refresh-release').click()
            page.wait_for_function("document.getElementById('release-state').dataset.status!=='checking'")
            page.evaluate('window.scrollTo(0,0)')
            page.wait_for_timeout(200)
            page.screenshot(path=str(output/f'{name}-hero.png'))
            page.screenshot(path=str(output/f'{name}-full.png'),full_page=True)
            print(name,'PASS no overflow, six real historical screenshots, exact channel, fingerprint, refresh, no errors')
            # Simulated offline retry must not relabel a verified stable build as
            # live or switch to an older pinned version within this session.
            if stable:
                page.unroute('**/api/latest')
                page.route('**/api/latest',lambda route: route.fulfill(status=200,json=metadata(False)))
                page.locator('#refresh-release').click()
                page.wait_for_function("document.getElementById('release-state').dataset.status!=='checking'")
                assert page.locator('#release-version').inner_text()=='1.0.0'
                assert page.locator('#release-state').get_attribute('data-status')=='pinned'
                assert 'Download saved release'==page.locator('#download-label').inner_text()
            page.close()
        b.close()
finally:
    server.terminate()
    server.wait(timeout=5)
