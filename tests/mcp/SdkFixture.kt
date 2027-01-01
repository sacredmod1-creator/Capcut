// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.mcp

/** A disposable host transport fixture, never a real user's open project.
 * Its private capability is written only to the parent test process pipe.
 */
fun main() {
    val server=LocalMcpServer(McpTools.all) { name,_ -> org.json.JSONObject().put("fixture",true).put("tool",name) }
    try {
        println(server.url)
        System.out.flush()
        readlnOrNull()
    } finally { server.close() }
}
