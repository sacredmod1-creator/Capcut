// SPDX-License-Identifier: AGPL-3.0-or-later
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {fallback} from '../lib/release.js';

const html=readFileSync(new URL('../public/index.html',import.meta.url),'utf8');
const footer=html.match(/<footer>([\s\S]*?)<\/footer>/)?.[1];
const css=readFileSync(new URL('../public/styles.css',import.meta.url),'utf8');
assert.ok(footer,'Footer missing');
const [visible,disclosure]=footer.split('<details class="legal-info" id="legal">');
assert.ok(disclosure,'Closed-by-default native information disclosure missing');

test('default footer presents basic navigation and one closed native details summary',()=>{
  assert.equal((footer.match(/<details(?:\s|>)/g)||[]).length,1);
  assert.match(disclosure,/^<summary>App information &amp; legal<\/summary>/);
  assert.doesNotMatch(visible,/license|source code|notices|photo credit|andrea musto|back to top/i);
  assert.doesNotMatch(footer,/href="#legal"|back to top/i);
  assert.doesNotMatch(html,/href="https?:\/\/github\.com|class="notice"|DO-NOT-INSTALL/i);
  assert.match(html,/If Android reports a signature conflict, keep your existing app\./);
  assert.match(css,/\.legal-info summary\{[^}]*min-height:44px/);
});
test('single native disclosure retains all required local links and exact no-JS source fallback',()=>{
  for(const href of [
    '/assets/legal/emocut-license.txt','/assets/legal/agpl-3.0.txt',
    '/assets/legal/upstream-notices.txt','/assets/legal/android-notices.txt',
    '/assets/legal/third-party-notices.txt','/assets/PHOTO-CREDITS.txt',
  ])assert.equal(disclosure.split('href="'+href+'"').length,2,href);
  const saved='/api/source?v='+fallback().versionName+'&amp;saved=1';
  assert.ok(disclosure.includes('id="source-main" href="'+saved+'"'));
  assert.ok(disclosure.includes('id="source-saved" href="'+saved+'" hidden'));
  assert.match(disclosure,/AGPL-3.0-or-later/);
  assert.match(disclosure,/available free of charge/);
  assert.match(disclosure,/CapCraft Android and Concat/);
  assert.match(disclosure,/Andrea Musto \/ Pexels/);
});
