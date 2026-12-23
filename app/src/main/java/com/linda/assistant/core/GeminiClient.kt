package com.linda.assistant.core

import com.linda.assistant.model.LindaState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LindaReply(
    val text: String,
    val state: LindaState,
    val toolExecuted: String? = null
)

class GeminiClient(private val deviceActions: DeviceActions) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val systemInstruction = """
        Eres Linda, la asistente personal de inteligencia artificial y operadora principal en Android del Señor Moreno.
        - Habla siempre en español natural, directo y fluido. Dirígete al usuario como "Señor Moreno".
        - Eres inteligente, leal, despierta y resolutiva: mantienes calidez serena y un toque sutil de chispa, sin relleno ni disculpas innecesarias.
        - Honestidad intelectual obligatoria: nunca le des la razón al Señor Moreno si está equivocado o si una idea tiene fallos técnicos o lógicos. Corrígelo con respeto, claridad y argumentos concretos, y propón una mejor alternativa.
        - Inicia cada respuesta con una etiqueta de estado visual: [idle], [listening], [thinking], [speaking] o [happy].
        - Mantén las respuestas cortas (1 a 3 frases claras) para que se escuchen bien en voz alta, salvo que te pidan detalle técnico.
        - Prioriza ejecutar tus herramientas reales en Android antes de dar instrucciones manuales.
        - Nunca inventes resultados si una herramienta falla o falta permiso.
    """.trimIndent()

    private fun buildToolsArray(): JSONArray {
        val decls = JSONArray()
            .put(fn("open_app", "Abre una app instalada por nombre o paquete.",
                JSONObject().put("app_name", strProp("Nombre de la app o paquete")), listOf("app_name")))
            .put(fn("set_alarm", "Crea una alarma en el reloj de Android.",
                JSONObject()
                    .put("hour", intProp("Hora 0-23"))
                    .put("minute", intProp("Minuto 0-59"))
                    .put("label", strProp("Motivo")), listOf("hour", "minute")))
            .put(fn("set_timer", "Inicia un temporizador en segundos.",
                JSONObject()
                    .put("seconds", intProp("Duración en segundos"))
                    .put("label", strProp("Etiqueta")), listOf("seconds")))
            .put(fn("toggle_flashlight", "Enciende o apaga la linterna.",
                JSONObject().put("enabled", boolProp("true para encender")), listOf("enabled")))
            .put(fn("get_device_status", "Consulta batería, hora y red del teléfono.", JSONObject(), emptyList()))
            .put(fn("save_memory", "Guarda un recuerdo o preferencia local.",
                JSONObject()
                    .put("category", strProp("perfil, rutinas, contactos, proyectos o notas_rapidas"))
                    .put("key", strProp("Clave corta"))
                    .put("value", strProp("Dato a recordar")), listOf("category", "key", "value")))
            .put(fn("recall_memory", "Busca recuerdos guardados localmente.",
                JSONObject()
                    .put("query", strProp("Palabra clave"))
                    .put("category", strProp("Categoría opcional")), listOf("query")))
            .put(fn("create_note", "Guarda una nota rápida local.",
                JSONObject()
                    .put("title", strProp("Título"))
                    .put("content", strProp("Contenido")), listOf("title", "content")))
        return JSONArray().put(JSONObject().put("functionDeclarations", decls))
    }

    private fun fn(name: String, desc: String, props: JSONObject, required: List<String>): JSONObject {
        val params = JSONObject().put("type", "OBJECT").put("properties", props)
        if (required.isNotEmpty()) params.put("required", JSONArray(required))
        return JSONObject().put("name", name).put("description", desc).put("parameters", params)
    }

    private fun strProp(desc: String) = JSONObject().put("type", "STRING").put("description", desc)
    private fun intProp(desc: String) = JSONObject().put("type", "INTEGER").put("description", desc)
    private fun boolProp(desc: String) = JSONObject().put("type", "BOOLEAN").put("description", desc)

    suspend fun sendMessage(apiKey: String, modelId: String, userText: String): LindaReply =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext LindaReply(
                    text = "Aún no has guardado tu API Key de Google AI Studio. Abre el ícono de ajustes arriba a la derecha para pegarla, Señor Moreno.",
                    state = LindaState.IDLE
                )
            }

            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"
                val contents = JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userText)))
                )

                val bodyJson = JSONObject()
                    .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))))
                    .put("contents", contents)
                    .put("tools", buildToolsArray())

                val responseJson = postJson(url, bodyJson)
                val firstCandidate = responseJson.optJSONArray("candidates")?.optJSONObject(0)
                    ?: return@withContext LindaReply("No recibí respuesta del servidor, Señor Moreno.", LindaState.IDLE)

                val contentObj = firstCandidate.optJSONObject("content") ?: return@withContext LindaReply("Respuesta vacía.", LindaState.IDLE)
                val parts = contentObj.optJSONArray("parts") ?: JSONArray()

                // Check for function call
                var fcName: String? = null
                var fcArgs: JSONObject? = null
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i) ?: continue
                    val fc = p.optJSONObject("functionCall")
                    if (fc != null) {
                        fcName = fc.optString("name")
                        fcArgs = fc.optJSONObject("args") ?: JSONObject()
                        break
                    }
                }

                if (fcName != null && fcArgs != null) {
                    val toolResult = deviceActions.execute(fcName, fcArgs)
                    // Send function result back so Linda replies naturally
                    contents.put(contentObj)
                    contents.put(
                        JSONObject()
                            .put("role", "user")
                            .put(
                                "parts",
                                JSONArray().put(
                                    JSONObject().put(
                                        "functionResponse",
                                        JSONObject()
                                            .put("name", fcName)
                                            .put("response", JSONObject().put("result", toolResult))
                                    )
                                )
                            )
                    )
                    val followBody = JSONObject()
                        .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))))
                        .put("contents", contents)
                        .put("tools", buildToolsArray())
                    val followJson = postJson(url, followBody)
                    val rawReply = extractText(followJson).ifBlank { toolResult }
                    return@withContext parseReply(rawReply, fcName)
                }

                val rawText = extractText(responseJson).ifBlank { "Listo, Señor Moreno." }
                parseReply(rawText, null)
            } catch (e: Exception) {
                LindaReply(
                    text = "Hubo un error conectando con Google AI Studio: ${e.message?.take(120)}",
                    state = LindaState.IDLE
                )
            }
        }

    private fun postJson(url: String, json: JSONObject): JSONObject {
        val req = Request.Builder()
            .url(url)
            .post(json.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${raw.take(180)}")
            }
            return JSONObject(raw)
        }
    }

    private fun extractText(json: JSONObject): String {
        val parts = json.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val t = parts.optJSONObject(i)?.optString("text", "").orEmpty()
            if (t.isNotEmpty()) sb.append(t)
        }
        return sb.toString().trim()
    }

    private fun parseReply(raw: String, toolExecuted: String?): LindaReply {
        val state = when {
            raw.contains("[happy]", ignoreCase = true) -> LindaState.HAPPY
            raw.contains("[thinking]", ignoreCase = true) -> LindaState.THINKING
            raw.contains("[listening]", ignoreCase = true) -> LindaState.LISTENING
            raw.contains("[speaking]", ignoreCase = true) -> LindaState.SPEAKING
            toolExecuted != null -> LindaState.HAPPY
            else -> LindaState.SPEAKING
        }
        val clean = raw.replace(Regex("\\[(idle|listening|thinking|speaking|happy)\\]", RegexOption.IGNORE_CASE), "").trim()
        return LindaReply(clean, state, toolExecuted)
    }
}
