package com.example.driver

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.example.MainActivity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.SocketException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val DEBUG_PACKAGE = "com.aistudio.applet.augdtl.debug"
private const val MAIN_ACTIVITY = "com.example.MainActivity"
private const val SERVER_PORT = 47653
private const val PROTOCOL_VERSION = 1
private const val RESPONSE_TIMEOUT_SECONDS = 120L

private class DriverActionException(val code: String, message: String) : Exception(message)

private fun errorResponse(code: String, message: String): JSONObject =
    JSONObject()
        .put("ok", false)
        .put("error", JSONObject().put("code", code).put("message", message))

class AgentDriverServerTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun serveDriver() {
        // Infinite animations on some match screens keep Compose busy forever when the
        // test clock auto-advances, causing waitForIdle to time out. Drive frames
        // manually via settleUi() instead.
        rule.mainClock.autoAdvance = false
        settleUi()
        val queue =
            LinkedBlockingQueue<Pair<JSONObject, CompletableFuture<JSONObject>>>()
        val server = ServerSocket()
        server.reuseAddress = true
        server.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), SERVER_PORT))

        val shutdownWritten = CompletableFuture<Boolean>()
        val activeSockets = ConcurrentHashMap.newKeySet<java.net.Socket>()
        var clientCounter = 0
        val acceptThread = Thread({
            try {
                while (!server.isClosed) {
                    val client = try {
                        server.accept()
                    } catch (_: SocketException) {
                        break
                    }
                    activeSockets.add(client)
                    val handler = Thread({
                        try {
                            client.use { handleClient(it, queue, shutdownWritten) }
                        } catch (_: Exception) {
                            // Client disconnected or server shut down.
                        } finally {
                            activeSockets.remove(client)
                        }
                    }, "agent-driver-client-${clientCounter++}")
                    handler.isDaemon = true
                    handler.start()
                }
            } catch (_: Exception) {
                // Server shutdown or transport teardown.
            }
        }, "agent-driver-socket")
        acceptThread.isDaemon = true
        acceptThread.start()

        var shutdownRequested = false
        try {
            while (true) {
                val (request, future) = queue.take()
                if (request.optString("cmd") == "shutdown") {
                    future.complete(JSONObject().put("ok", true))
                    shutdownRequested = true
                    break
                }
                val response = try {
                    dispatch(request)
                } catch (e: DriverActionException) {
                    errorResponse(e.code, e.message ?: e.code)
                } catch (e: Throwable) {
                    errorResponse("bad_request", e.message ?: e.javaClass.simpleName)
                }
                future.complete(response)
            }
        } finally {
            try {
                server.close()
            } catch (_: Exception) {
            }
            acceptThread.join(2000)
            if (shutdownRequested) {
                try {
                    shutdownWritten.get(2, TimeUnit.SECONDS)
                } catch (_: Exception) {
                }
            }
            for (socket in activeSockets) {
                try {
                    socket.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun handleClient(
        socket: java.net.Socket,
        queue: LinkedBlockingQueue<Pair<JSONObject, CompletableFuture<JSONObject>>>,
        shutdownWritten: CompletableFuture<Boolean>,
    ) {
        val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
        val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
        while (true) {
            val line = reader.readLine() ?: return
            if (line.isBlank()) continue
            val request = try {
                JSONObject(line)
            } catch (e: Exception) {
                if (!writeLine(writer, errorResponse("bad_request", "invalid JSON"))) return
                continue
            }
            val future = CompletableFuture<JSONObject>()
            queue.put(Pair(request, future))
            val response = try {
                future.get(RESPONSE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            } catch (e: Exception) {
                errorResponse("timeout", "no response from test thread: ${e.message}")
            }
            val written = writeLine(writer, response)
            if (request.optString("cmd") == "shutdown") {
                shutdownWritten.complete(written)
                return
            }
            if (!written) return
        }
    }

    private fun writeLine(writer: BufferedWriter, payload: JSONObject): Boolean {
        return try {
            writer.write(payload.toString())
            writer.write("\n")
            writer.flush()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun dispatch(request: JSONObject): JSONObject {
        return when (val cmd = request.optString("cmd")) {
            "ping" -> JSONObject()
                .put("ok", true)
                .put("package", DEBUG_PACKAGE)
                .put("version", PROTOCOL_VERSION)
            "snapshot" -> handleSnapshot(request)
            "act" -> handleAct(request)
            "state" -> JSONObject()
                .put("ok", true)
                .put("package", DEBUG_PACKAGE)
                .put("activity", MAIN_ACTIVITY)
            "screenshot" -> handleScreenshot()
            "reset" -> handleReset()
            else -> throw DriverActionException("bad_request", "unknown command: $cmd")
        }
    }

    private fun settleUi(frames: Int = 24) {
        val previous = rule.mainClock.autoAdvance
        rule.mainClock.autoAdvance = false
        try {
            repeat(frames) {
                rule.mainClock.advanceTimeByFrame()
                rule.waitForIdle()
            }
        } finally {
            rule.mainClock.autoAdvance = previous
        }
    }

    private fun handleSnapshot(request: JSONObject): JSONObject {
        settleUi(2)
        val rootNodes = rule.onAllNodes(isRoot(), useUnmergedTree = false)
            .fetchSemanticsNodes()
        val rootBounds =
            rootNodes.maxByOrNull { node ->
                val bounds = node.boundsInRoot
                bounds.width * bounds.height
            }?.boundsInRoot
        val width = rootBounds?.width?.roundToInt() ?: 0
        val height = rootBounds?.height?.roundToInt() ?: 0
        val nodes = rule.onAllNodes(
            SemanticsMatcher("all nodes") { true },
            useUnmergedTree = false,
        ).fetchSemanticsNodes()

        val array = JSONArray()
        var index = 0
        for (node in nodes) {
            val testTag = node.config.getOrNull(SemanticsProperties.TestTag)
            val text = nodeText(node)
            val description = nodeDescription(node)
            if (testTag == null && text == null && description == null) continue
            val bounds = node.boundsInRoot
            val boundsArray = JSONArray()
                .put(bounds.left.roundToInt())
                .put(bounds.top.roundToInt())
                .put(bounds.right.roundToInt())
                .put(bounds.bottom.roundToInt())
            array.put(
                JSONObject()
                    .put("index", index)
                    .put("testTag", testTag ?: JSONObject.NULL)
                    .put("text", text ?: JSONObject.NULL)
                    .put("contentDescription", description ?: JSONObject.NULL)
                    .put("role", node.config.getOrNull(SemanticsProperties.Role)?.toString() ?: JSONObject.NULL)
                    .put("enabled", node.config.getOrNull(SemanticsProperties.Disabled) == null)
                    .put("clickable", node.config.getOrNull(SemanticsActions.OnClick) != null)
                    .put("selected", node.config.getOrNull(SemanticsProperties.Selected) ?: false)
                    .put("bounds", boundsArray)
            )
            index++
        }
        val response = JSONObject()
            .put("ok", true)
            .put("width", width)
            .put("height", height)
            .put("nodes", array)
        if (request.optBoolean("screenshot", false)) {
            response.put("png_base64", captureScreenshotBase64())
        }
        return response
    }

    private fun nodeText(node: SemanticsNode): String? {
        val text = node.config.getOrNull(SemanticsProperties.Text) ?: return null
        return text.joinToString(" ") { it.text }
    }

    private fun nodeDescription(node: SemanticsNode): String? {
        val description = node.config.getOrNull(SemanticsProperties.ContentDescription) ?: return null
        return description.joinToString(" ")
    }

    private fun handleAct(request: JSONObject): JSONObject {
        val op = request.optString("op")
        val startedAt = System.nanoTime()
        when (op) {
            "click" -> {
                val matcher = selectorFromRequest(request)
                val node = findUniqueNode(matcher)
                ensureClickable(node)
                rule.onNode(matcher, useUnmergedTree = false).performClick()
            }
            "type" -> {
                val value = requiredString(request, "text")
                val matcher = selectorFromRequest(request)
                val node = findUniqueNode(matcher)
                val disabled = node.config.getOrNull(SemanticsProperties.Disabled) != null
                val editable = node.config.getOrNull(SemanticsActions.SetText) != null
                if (disabled || !editable) {
                    throw DriverActionException("not_clickable", "selected node does not accept text input")
                }
                rule.onNode(matcher, useUnmergedTree = false).performTextInput(value)
            }
            "back" -> Espresso.pressBack()
            "wait" -> handleWait(request)
            "scroll_to" -> {
                val matcher = selectorFromRequest(request)
                findUniqueNode(matcher)
                val previousAutoAdvance = rule.mainClock.autoAdvance
                rule.mainClock.autoAdvance = true
                try {
                    rule.onNode(matcher, useUnmergedTree = false).performScrollTo()
                } catch (e: Throwable) {
                    throw DriverActionException(
                        "not_clickable",
                        "scroll_to failed: ${e.message ?: e.javaClass.simpleName}",
                    )
                } finally {
                    rule.mainClock.autoAdvance = previousAutoAdvance
                }
            }
            "swipe" -> {
                val direction = requiredString(request, "direction")
                when (direction) {
                    "up" -> rule.onRoot(useUnmergedTree = false).performTouchInput { swipeUp() }
                    "down" -> rule.onRoot(useUnmergedTree = false).performTouchInput { swipeDown() }
                    else -> throw DriverActionException("bad_request", "invalid direction: $direction")
                }
            }
            "tap" -> {
                val x = normalizedCoordinate(request, "x")
                val y = normalizedCoordinate(request, "y")
                rule.onRoot(useUnmergedTree = false).performTouchInput {
                    click(Offset(x * width, y * height))
                }
            }
            else -> throw DriverActionException("bad_request", "unknown op: $op")
        }
        settleUi()
        val durationMs = ((System.nanoTime() - startedAt) / 1_000_000L).toInt()
        return JSONObject().put("ok", true).put("duration_ms", durationMs)
    }

    private fun handleWait(request: JSONObject) {
        val timeoutMs = request.optLong("timeout_ms", 5000L).coerceAtLeast(0L)
        val selector = request.optJSONObject("selector") ?: return
        val matcher = buildMatcher(selector)
        val deadline = System.nanoTime() + timeoutMs * 1_000_000L
        while (true) {
            settleUi(1)
            val count = rule.onAllNodes(matcher, useUnmergedTree = false)
                .fetchSemanticsNodes().size
            if (count == 1) return
            if (count > 1) {
                throw DriverActionException("ambiguous_selector", "selector matched $count nodes")
            }
            if (System.nanoTime() >= deadline) {
                throw DriverActionException("timeout", "selector not found within ${timeoutMs}ms")
            }
            Thread.sleep(50)
        }
    }

    private fun selectorFromRequest(request: JSONObject): SemanticsMatcher {
        val selector = request.optJSONObject("selector")
            ?: throw DriverActionException("bad_request", "missing selector")
        return buildMatcher(selector)
    }

    private fun buildMatcher(selector: JSONObject): SemanticsMatcher {
        val testTag = optionalString(selector, "testTag")
        val testTagPrefix = optionalString(selector, "testTagPrefix")
        val text = optionalString(selector, "text")
        val textContains = optionalString(selector, "textContains")
        val contentDescription = optionalString(selector, "contentDescription")
        if (
            testTag == null && testTagPrefix == null && text == null &&
            textContains == null && contentDescription == null
        ) {
            throw DriverActionException(
                "bad_request",
                "selector requires at least one criterion",
            )
        }
        return SemanticsMatcher("driver selector") { node ->
            val nodeTag = node.config.getOrNull(SemanticsProperties.TestTag)
            val nodeTextValue = nodeText(node)
            val nodeDescValue = nodeDescription(node)
            (testTag == null || nodeTag == testTag) &&
                (testTagPrefix == null || nodeTag?.startsWith(testTagPrefix) == true) &&
                (text == null || nodeTextValue == text) &&
                (textContains == null || nodeTextValue?.contains(textContains) == true) &&
                (contentDescription == null || nodeDescValue == contentDescription)
        }
    }

    private fun optionalString(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val value = obj.opt(key)
        if (value !is String) {
            throw DriverActionException("bad_request", "$key must be a string")
        }
        return value
    }

    private fun requiredString(obj: JSONObject, key: String): String {
        return optionalString(obj, key)
            ?: throw DriverActionException("bad_request", "missing $key")
    }

    private fun normalizedCoordinate(obj: JSONObject, key: String): Float {
        if (!obj.has(key) || obj.isNull(key)) {
            throw DriverActionException("bad_request", "missing $key")
        }
        val value = obj.opt(key)
        if (value !is Number) {
            throw DriverActionException("bad_request", "$key must be a number")
        }
        val normalized = value.toDouble()
        if (normalized.isNaN() || normalized < 0.0 || normalized > 1.0) {
            throw DriverActionException("bad_request", "$key must be in [0, 1]")
        }
        return normalized.toFloat()
    }

    private fun findUniqueNode(matcher: SemanticsMatcher): SemanticsNode {
        settleUi(1)
        val nodes = rule.onAllNodes(matcher, useUnmergedTree = false).fetchSemanticsNodes()
        if (nodes.isEmpty()) {
            throw DriverActionException("selector_not_found", "selector matched no nodes")
        }
        if (nodes.size > 1) {
            throw DriverActionException(
                "ambiguous_selector",
                "selector matched ${nodes.size} nodes",
            )
        }
        return nodes.first()
    }

    private fun ensureClickable(node: SemanticsNode) {
        val disabled = node.config.getOrNull(SemanticsProperties.Disabled) != null
        val clickable = node.config.getOrNull(SemanticsActions.OnClick) != null
        if (disabled) {
            throw DriverActionException("not_clickable", "selected node is disabled")
        }
        if (!clickable) {
            throw DriverActionException("not_clickable", "selected node has no click action")
        }
    }

    private fun captureScreenshotBase64(): String {
        settleUi(1)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ?: throw DriverActionException("timeout", "takeScreenshot returned null")
        val output = ByteArrayOutputStream()
        val compressed = try {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        } finally {
            bitmap.recycle()
        }
        if (!compressed) {
            throw DriverActionException("bad_request", "failed to encode screenshot as PNG")
        }
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    private fun handleScreenshot(): JSONObject {
        val encoded = captureScreenshotBase64()
        return JSONObject().put("ok", true).put("png_base64", encoded)
    }

    private fun handleReset(): JSONObject {
        settleUi()
        rule.activityRule.scenario.recreate()
        settleUi()
        return JSONObject().put("ok", true)
    }
}
