package com.debloat.hyperos.data.profile

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

object ProfileSerializer {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun serialize(profile: DebloatProfileDto): String {
        return json.encodeToString(profile)
    }

    fun serializeToStream(profile: DebloatProfileDto, outputStream: OutputStream) {
        val string = serialize(profile)
        outputStream.bufferedWriter().use { it.write(string) }
    }

    fun deserialize(jsonString: String): DebloatProfileDto {
        return json.decodeFromString<DebloatProfileDto>(jsonString)
    }

    fun deserializeFromStream(inputStream: InputStream): DebloatProfileDto {
        val jsonString = inputStream.bufferedReader().use { it.readText() }
        return deserialize(jsonString)
    }
}
