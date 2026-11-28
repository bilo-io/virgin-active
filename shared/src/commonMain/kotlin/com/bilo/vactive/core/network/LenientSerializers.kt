package com.bilo.vactive.core.network

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Decodes a JSON array element by element and **skips** elements that fail to decode, so one malformed
 * entry (a class with a missing field) doesn't take down the whole response. A non-array decodes as empty.
 *
 * Use on a property: `@Serializable(with = LenientListSerializer::class) val items: List<X> = emptyList()`.
 */
class LenientListSerializer<T>(
    private val elementSerializer: KSerializer<T>,
) : KSerializer<List<T>> {
    private val delegate = ListSerializer(elementSerializer)

    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun deserialize(decoder: Decoder): List<T> {
        val input = decoder.asJsonDecoder()
        val array = input.decodeJsonElement() as? JsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            try {
                input.json.decodeFromJsonElement(elementSerializer, element)
            } catch (_: IllegalArgumentException) {
                // SerializationException is an IllegalArgumentException: skip the bad element.
                null
            }
        }
    }

    override fun serialize(
        encoder: Encoder,
        value: List<T>,
    ) = delegate.serialize(encoder, value)
}

/**
 * Base for a polymorphic type keyed on a `"type"` string that must **never throw** on input it doesn't
 * understand: an unseen type, or a known type with a missing or invalid field, decodes to [unknown]
 * carrying the raw JSON. Decode-only: the app never sends these types.
 */
abstract class TypeDiscriminatedSerializer<T : Any>(
    serialName: String,
    private val subtypes: Map<String, KSerializer<out T>>,
) : KSerializer<T> {
    override val descriptor: SerialDescriptor =
        SerialDescriptor(serialName, JsonElement.serializer().descriptor)

    /** The fallback for an unseen or undecodable [type] (`null` when the element has no `type`). */
    protected abstract fun unknown(
        type: String?,
        raw: JsonElement,
    ): T

    override fun deserialize(decoder: Decoder): T {
        val input = decoder.asJsonDecoder()
        val element = input.decodeJsonElement()
        val type = ((element as? JsonObject)?.get(TYPE_KEY) as? JsonPrimitive)?.contentOrNull
        val strategy = subtypes[type] ?: return unknown(type, element)
        return try {
            input.json.decodeFromJsonElement(strategy, element)
        } catch (_: IllegalArgumentException) {
            unknown(type, element)
        }
    }

    override fun serialize(
        encoder: Encoder,
        value: T,
    ): Unit = throw SerializationException("${descriptor.serialName} is decode-only")

    private companion object {
        const val TYPE_KEY = "type"
    }
}

private fun Decoder.asJsonDecoder(): JsonDecoder =
    this as? JsonDecoder ?: throw SerializationException("Only JSON is supported, got ${this::class.simpleName}")
