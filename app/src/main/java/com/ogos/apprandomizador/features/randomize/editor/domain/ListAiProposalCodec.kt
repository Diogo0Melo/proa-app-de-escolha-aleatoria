package com.ogos.apprandomizador.features.randomize.editor.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

object ListAiProposalCodec {
    const val MAX_DESCRIPTION_LENGTH = 2000

    fun prompt(description: String, topic: String, rows: List<EditorRow>, generateColors: Boolean): String {
        val context = buildJsonObject {
            put("description", description)
            put("currentTitle", topic)
            putJsonArray("currentItems") {
                rows.filterNot { it.isEmpty }.forEach { row ->
                    addJsonObject {
                        put("key", row.key)
                        put("name", row.name)
                        put("quantity", row.quantity)
                        put("enabled", row.enabled)
                        if (generateColors) put("color", "#%06X".format(row.color and 0xFFFFFF))
                    }
                }
            }
        }
        val colorField = if (generateColors) ",\"color\":\"#RRGGBB\"" else ""
        return """
            Crie ou edite uma lista de roleta conforme a descrição. Use a lista atual como contexto,
            mantendo os itens não afetados pelo pedido. Retorne a lista final completa, não apenas diferenças.
            Retorne somente um objeto JSON: {"title":"Título","items":[{"key":null,"name":"Item","quantity":1$colorField}]}.
            Retorne a mesma chave numérica para cada item existente que for mantido ou modificado,
            inclusive ao renomear ou reordenar. Use "key":null para itens novos. Nunca reuse uma chave.
            Título não vazio com até ${ListValidator.TITLE_MAX_LENGTH} caracteres, nomes não vazios com até
            ${ListValidator.ITEM_NAME_MAX_LENGTH} caracteres, no mínimo ${ListValidator.MIN_ITEMS} itens.
            Quantidade inteira de ${ListValidator.MIN_QUANTITY} a ${ListValidator.MAX_QUANTITY}, padrão 1;
            mantenha quantidades existentes quando não houver pedido de alteração.
            ${if (generateColors) "Escolha uma cor hexadecimal opaca #RRGGBB por item, respeitando as cores pedidas." else ""}
            Dados JSON da solicitação:
            $context
        """.trimIndent()
    }

    fun parse(raw: String, generateColors: Boolean): ListAiProposal? {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val root = runCatching { Json.parseToJsonElement(cleaned) as? JsonObject }.getOrNull() ?: return null
        val topic = root["title"].stringValue() ?: return null
        val items = root["items"] as? JsonArray ?: return null
        val result = items.map { element ->
            val item = element as? JsonObject ?: return null
            val key = when (val value = item["key"]) {
                JsonNull -> null
                is JsonPrimitive -> value.takeUnless { it.isString }?.longOrNull
                    ?.takeIf { it.toString() == value.content } ?: return null
                else -> return null
            }
            val name = item["name"].stringValue() ?: return null
            val quantity = if ("quantity" in item) {
                (item["quantity"] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull ?: return null
            } else ListValidator.MIN_QUANTITY
            val color = if (generateColors) parseColor(item["color"].stringValue()) else null
            ProposedItem(name, quantity, color, key)
        }
        // O validador final é aplicado após a atribuição das cores, inclusive para duplicatas.
        if (result.any { it.name.isBlank() } || topic.isBlank()) return null
        return ListAiProposal(topic, result)
    }

    private fun JsonElement?.stringValue(): String? =
        (this as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()

    private fun parseColor(value: String?): Long? = value
        ?.takeIf { it.matches(Regex("#[0-9a-fA-F]{6}")) }
        ?.substring(1)?.toLongOrNull(16)?.let { 0xFF000000L or it }
}
