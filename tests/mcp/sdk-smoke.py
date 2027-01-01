#!/usr/bin/env python3
"""Optional real Python MCP SDK integration test. Install the official mcp SDK
in an isolated test environment, then set EMOCUT_TEST_MCP_SDK=1 for the host script.
This uses only a disposable loopback host fixture; no assistant API or device.
"""
import asyncio
import importlib.metadata
import os
import subprocess
import sys
from mcp import ClientSession
from mcp.client.streamable_http import streamablehttp_client

async def check(url):
    async with streamablehttp_client(url, timeout=5, sse_read_timeout=5) as (read, write, _):
        async with ClientSession(read, write) as client:
            init = await client.initialize()
            assert init.protocolVersion in {"2025-11-25", "2025-06-18", "2025-03-26"}
            assert init.serverInfo.name == "EmoCut Native MCP"
            tools = await client.list_tools()
            assert {"project_list", "effect_search", "project_preview"} <= {t.name for t in tools.tools}
            result = await client.call_tool("project_list", {})
            assert not result.isError and result.structuredContent == {"fixture": True, "tool": "project_list"}
            invalid = await client.call_tool("project_get", {})
            assert invalid.isError
            print("PASS official Python MCP SDK", importlib.metadata.version("mcp"), init.protocolVersion)

def main():
    # Loopback fixture must not send its capability through an environment proxy.
    os.environ["NO_PROXY"] = "127.0.0.1,localhost"
    os.environ["no_proxy"] = "127.0.0.1,localhost"
    for name in ("HTTP_PROXY","HTTPS_PROXY","ALL_PROXY","http_proxy","https_proxy","all_proxy"):
        os.environ.pop(name,None)
    child = subprocess.Popen(sys.argv[1:], stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True)
    try:
        url = child.stdout.readline().strip()
        assert url.startswith("http://127.0.0.1:") and url.endswith("/mcp")
        try:
            asyncio.run(check(url))
        except Exception:
            # SDK/network exceptions can contain the test capability URL.
            raise SystemExit("SDK compatibility smoke failed (private URL suppressed)") from None
    finally:
        child.stdin.close()
        try:
            child.wait(timeout=5)
        except subprocess.TimeoutExpired:
            child.kill()
            child.wait()
if __name__ == "__main__":
    main()
