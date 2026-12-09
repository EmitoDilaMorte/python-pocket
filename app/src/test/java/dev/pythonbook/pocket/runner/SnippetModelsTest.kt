package dev.pythonbook.pocket.runner

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnippetModelsTest {

    @Test
    fun `parses the code field sent by the book`() {
        val request = SnippetRequest.fromBridgePayload("""{"code":"print(2 + 3)"}""")

        assertEquals("print(2 + 3)", request?.code)
    }

    @Test
    fun `rejects a missing or blank code field`() {
        assertNull(SnippetRequest.fromBridgePayload("""{"code":""}"""))
        assertNull(SnippetRequest.fromBridgePayload("""{"code":"   "}"""))
        assertNull(SnippetRequest.fromBridgePayload("""{"nope":"print(1)"}"""))
        assertNull(SnippetRequest.fromBridgePayload("not json"))
    }

    @Test
    fun `measures the utf-8 payload size`() {
        val request = SnippetRequest("print('á')")

        assertEquals("print('á')".toByteArray(Charsets.UTF_8).size, request.codeSizeBytes())
        assertTrue(request.codeSizeBytes() < SnippetRequest.MAX_CODE_BYTES)
    }

    @Test
    fun `serializes the shape the JavaScript renderer expects`() {
        val json = ExecResult.success(stdout = "5", stderr = "").toJson()

        assertTrue(json.getBoolean("success"))
        assertEquals("5", json.getString("stdout"))
        assertEquals("", json.getString("stderr"))
        assertEquals("success", json.getString("exitDetail"))
    }

    @Test
    fun `typed failures keep the reason out of the payload`() {
        val result = ExecResult.failed(ExecFailure.TIMEOUT)
        val json = JSONObject(result.toJson().toString())

        assertFalse(json.getBoolean("success"))
        assertEquals("TIMEOUT", json.getString("exitDetail"))
        assertEquals(ExecFailure.TIMEOUT, result.failure)
    }
}
