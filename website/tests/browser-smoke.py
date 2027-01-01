#!/usr/bin/env python3
"""Optional Playwright render and UI checks, using synthetic stable metadata only."""
import json, os, subprocess, time
from pathlib import Path
from playwright.sync_api import sync_playwright

root = Path(__file__).resolve().parents[1]
pinned = json.loads((root/'lib/pinned-release.json').read_text())
port = 4319
major, minor, patch = map(int,pinned['versionName'].split('-')[0].split('.'))
future_version=f'{major}.{minor}.{patch+1}'
future_code=(((major*100+minor)*100+patch+1)*100+99)*10+2
output = Path(os.environ.get('EMOCUT_PROOF_DIR', str(root.parent / 'browser-proof')))
output.mkdir(parents=True, exist_ok=True)

def metadata(stable):
    r = {**pinned, 'status':'live' if stable else 'pinned',
         'channel':'stable' if stable or '-beta.' not in pinned['versionName'] else 'earlier',
         'notes':['Local fixture: stable metadata rendering test'] if stable else pinned['notes'].splitlines()[:3]}
    if stable:
        r.update(versionName=future_version, versionCode=future_code)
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
            assert page.locator('#screenshots figure').count()==min(12,len(json.loads((root/'public/screenshots.json').read_text())))
            version = future_version if stable else pinned['versionName']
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
            # Marketing content has no repository promotion; source access
            # and exact source archives remain real and accessible in legal.
            assert 'github' not in page.locator('body').inner_text().lower()
            assert page.locator('#download-main').get_attribute('href').startswith('/api/download?v=')
            if not stable:
                # Real same-origin route, do not follow/download the actual APK.
                response=page.request.get(f'http://127.0.0.1:{port}'+page.locator('#download-main').get_attribute('href'),max_redirects=0)
                assert response.status==302 and response.headers['location']==pinned['url']
                assert response.headers['x-emocut-release-status']=='pinned'
            # One native, closed-by-default footer disclosure, including on
            # small screens. No prominent license buttons/credit text remain.
            footer=page.locator('footer')
            summary=footer.locator('#legal > summary')
            assert footer.locator('details').count()==1
            assert summary.inner_text()=='App information & legal'
            assert footer.locator('#legal').get_attribute('open') is None
            assert not footer.locator('#source-main').is_visible()
            assert not footer.locator('a[href="/assets/legal/agpl-3.0.txt"]').is_visible()
            assert not footer.locator('a[href="/assets/PHOTO-CREDITS.txt"]').is_visible()
            assert 'back to top' not in footer.inner_text().lower()
            assert 'andrea musto' not in footer.inner_text().lower()
            assert 'license' not in footer.inner_text().lower()
            assert not page.locator('#install .notice').count()
            assert 'signature conflict' in page.locator('#install').inner_text().lower()
            assert summary.bounding_box()['height']>=44
            summary.focus()
            page.keyboard.press('Enter')
            assert footer.locator('#legal').get_attribute('open') is not None
            assert 'corresponding source' in footer.locator('#legal').inner_text().lower()
            assert 'github' not in page.locator('body').inner_text().lower()
            assert page.locator('#legal a[href="/assets/legal/emocut-license.txt"]').is_visible()
            assert page.locator('#legal a[href="/assets/legal/agpl-3.0.txt"]').is_visible()
            assert page.locator('#source-main').get_attribute('href') == f'/api/source?v={version}'+('' if stable else '&saved=1')
            assert not page.locator('a[href^="https://github.com"]').count()
            if not stable:
                response=page.request.get(f'http://127.0.0.1:{port}'+page.locator('#source-main').get_attribute('href'),max_redirects=0)
                assert response.status==302
                assert response.headers['location'].endswith('/archive/refs/tags/emocut-v'+pinned['versionName']+'.zip')
            assert page.locator('#legal a[href="/assets/legal/upstream-notices.txt"]').is_visible()
            assert page.locator('#legal a[href="/assets/legal/third-party-notices.txt"]').is_visible()
            assert page.locator('#legal a[href="/assets/PHOTO-CREDITS.txt"]').is_visible()
            assert page.request.get(f'http://127.0.0.1:{port}/assets/legal/agpl-3.0.txt').body()==(root/'../LICENSE').read_bytes()
            assert 'capcraft android and concat' in footer.locator('#legal').inner_text().lower()
            assert page.evaluate('document.documentElement.scrollWidth-window.innerWidth')<=0
            summary.click()
            assert footer.locator('#legal').get_attribute('open') is None
            assert not footer.locator('#source-main').is_visible()
            footer.scroll_into_view_if_needed()
            page.screenshot(path=str(output/f'{name}-footer.png'))
            page.locator('#release-details details summary').click()
            assert len(page.locator('#file-hash').inner_text())==64
            page.locator('#release-details details summary').click()
            page.locator('#refresh-release').click()
            page.wait_for_function("document.getElementById('release-state').dataset.status!=='checking'")
            page.evaluate('window.scrollTo(0,0)')
            page.wait_for_timeout(200)
            page.screenshot(path=str(output/f'{name}-hero.png'))
            page.screenshot(path=str(output/f'{name}-full.png'),full_page=True)
            print(name,'PASS no overflow, real captures, exact channel/source, fingerprint, refresh, no errors')
            # Simulated offline retry must not relabel a verified stable build as
            # live or switch to an older pinned version within this session.
            if stable:
                page.unroute('**/api/latest')
                page.route('**/api/latest',lambda route: route.fulfill(status=200,json=metadata(False)))
                page.locator('#refresh-release').click()
                page.wait_for_function("document.getElementById('release-state').dataset.status!=='checking'")
                assert page.locator('#release-version').inner_text()==future_version
                assert page.locator('#release-state').get_attribute('data-status')=='pinned'
                assert 'Retry checked release'==page.locator('#download-label').inner_text()
                assert not page.locator('#saved-option').is_hidden()
                assert page.locator('#saved-download').get_attribute('href')==f'/api/download?v={pinned["versionName"]}&saved=1'
                assert page.locator('#source-main').get_attribute('href')==f'/api/source?v={future_version}'
                assert page.locator('#source-saved').get_attribute('href')==f'/api/source?v={pinned["versionName"]}&saved=1'

            page.close()
        # Native summary navigation and exact saved source/download anchors
        # must work on a small viewport even when JavaScript is disabled.
        offline=b.new_page(viewport={'width':320,'height':800},java_script_enabled=False)
        offline.goto(f'http://127.0.0.1:{port}/',wait_until='load')
        assert offline.locator('#legal').get_attribute('open') is None
        assert not offline.locator('#source-main').is_visible()
        assert offline.locator('#download-main').get_attribute('href')==f'/api/download?v={pinned["versionName"]}&saved=1'
        offline.locator('#legal > summary').click()
        assert offline.locator('#source-main').is_visible()
        assert offline.locator('#source-main').get_attribute('href')==f'/api/source?v={pinned["versionName"]}&saved=1'
        assert offline.locator('#legal a[href="/assets/PHOTO-CREDITS.txt"]').is_visible()
        assert offline.evaluate('document.documentElement.scrollWidth-window.innerWidth')<=0
        offline.close()
        b.close()
finally:
    server.terminate()
    server.wait(timeout=5)
