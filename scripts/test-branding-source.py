#!/usr/bin/env python3
"""Regression check for the visible Android branding contract; not an emulator test."""
from pathlib import Path
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parent.parent
MAIN=ROOT/"src/crates/capcraft-android/android/app/src/main"
JAVA=MAIN/"java/io/github/artcraftandroid/capcraft"
values={x.attrib["name"]:x.text for x in ET.parse(MAIN/"res/values/strings.xml").getroot()}
expected={
    "app_name":"EmoCut Studio","share_label":"Edit in EmoCut Studio","about_title":"About EmoCut Studio",
    "brand_mark_description":"EmoCut Studio motion mark","ai_connection_channel":"EmoCut Studio AI connection",
    "ai_connection_title":"EmoCut Studio AI Connection","export_channel":"EmoCut Studio exports",
    "export_notification_title":"EmoCut Studio — exporting video",
}
assert all(values[k]==v for k,v in expected.items())
assert "EmoCut Studio" in values["install_permission_hint"]
ns="{http://schemas.android.com/apk/res/android}"
manifest=ET.parse(MAIN/"AndroidManifest.xml").getroot().find("application")
assert manifest.attrib[ns+"label"]=="@string/app_name"
assert manifest.find("activity/intent-filter[@"+ns+"label='@string/share_label']") is not None
assert manifest.attrib[ns+"name"]==".CapCraftApplication" # internal class unchanged
assert manifest.find("provider").attrib[ns+"authorities"]=="${applicationId}.files"
home=(JAVA/"ui/home/HomeScreen.kt").read_text()
assert 'SettingRow(stringResource(R.string.about_title), null, onAbout)' in home
assert 'Page(stringResource(R.string.about_title), onBack' in home
assert 'Text(stringResource(R.string.app_name)' in home
assert 'Text("EmoCut License")' in home
assert '"PROJECT_NOTICE.txt" to "Upstream copyright notices"' in home
assert '"NOTICE.md" to "Android software notices"' in home
assert 'Text("Included software notices"' in home
assert 'Page(if (showingNotices) "Software notices" else "EmoCut License"' in home
assert 'Text("Get corresponding source"' in home and 'uriHandler.openUri(SOURCE_URL)' in home
assert 'Text("Corresponding source (AGPL):' not in home
assert 'fun newProjectName' in home and 'SimpleDateFormat("MMdd", Locale.US)' in home
entry=(JAVA/"MainActivity.kt").read_text()
assert 'Text(stringResource(R.string.app_name)' in entry
mcp=(JAVA/"mcp/McpConnectionService.kt").read_text()
assert 'CHANNEL="capcraft_ai_connection"' in mcp
assert 'getString(R.string.ai_connection_channel)' in mcp and 'getString(R.string.ai_connection_title)' in mcp
export=(JAVA/"engine/ExportService.kt").read_text()
assert 'CHANNEL = "export"' in export
assert 'getString(R.string.export_channel)' in export and 'getString(R.string.export_notification_title)' in export
picker=(JAVA/"ui/editor/panels/Pickers.kt").read_text()
assert 'Text(catalogueDisplayName(id,all.firstOrNull{it.id==id}?.name)' in picker
assert 'FILE = "capcraft-favorites"' in picker and 'FILE = "capcraft-presets"' in picker
server=(JAVA/"mcp/LocalMcpServer.kt").read_text()
assert 'EmoCut Native MCP' in server and 'based on CapCraft and Concat' in server and 'Corresponding source:' in server
assert 'lib/arm64-v8a/libcapcraft_android.so' in (JAVA/"update/StudioUpdates.kt").read_text()
assert 'getString(io.github.artcraftandroid.capcraft.R.string.install_permission_hint)' in (JAVA/"update/UpdatePrompt.kt").read_text()
print("PASS canonical launcher/share, About/Home/loading, notification labels, effect fallback, updater permission copy, legal and compatibility namespace checks")
