package com.personal.finanzas.util

import android.content.Context
import android.net.Uri
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Escritura y lectura de archivos usando el selector de archivos de Android.
 *
 * Android entrega un "Uri" (la dirección del archivo que eligió el usuario).
 * La app solo puede escribir en ese archivo, no en todo el teléfono.
 */
object ArchivosUtil {

    // Marca invisible al inicio del archivo para que Excel muestre bien las tildes
    private const val MARCA_UTF8 = "﻿"

    /**
     * Guarda texto en el archivo elegido.
     * Devuelve true si salió bien y false si hubo algún problema.
     */
    fun escribirTexto(context: Context, uri: Uri, texto: String, conMarcaUtf8: Boolean = true): Boolean {
        return try {
            val salida = context.contentResolver.openOutputStream(uri) ?: return false
            salida.use { archivo ->
                val contenido = if (conMarcaUtf8) MARCA_UTF8 + texto else texto
                archivo.write(contenido.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Lee todo el texto de un archivo elegido. Devuelve null si no se pudo leer. */
    fun leerTexto(context: Context, uri: Uri): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            bytes?.let { decodificar(it) }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Convierte los bytes de un archivo en texto, adivinando su codificación.
     *
     * ¿Por qué hace falta? Excel en Windows guarda los CSV en "Windows-1252",
     * una codificación antigua en la que la é ocupa 1 byte. En UTF-8 ocupa 2.
     * Si se lee un archivo de Excel como si fuera UTF-8, "débito" se ve como
     * "dÃ©bito" o con símbolos raros.
     *
     * La solución: se intenta leer como UTF-8 de forma estricta. Si los bytes
     * no son UTF-8 válido, entonces el archivo viene de Excel y se lee
     * como Windows-1252.
     */
    fun decodificar(bytes: ByteArray): String {
        val lector = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            lector.decode(ByteBuffer.wrap(bytes)).toString().removePrefix(MARCA_UTF8)
        } catch (e: CharacterCodingException) {
            // No era UTF-8: se lee con la codificación de Excel en Windows
            String(bytes, CODIFICACION_EXCEL)
        }
    }

    /**
     * Windows-1252 es la codificación de Excel en Windows.
     * Si algún teléfono no la tuviera, se usa ISO-8859-1, que es casi igual
     * (las tildes y la ñ se leen exactamente igual en las dos).
     */
    private val CODIFICACION_EXCEL: Charset = try {
        Charset.forName("windows-1252")
    } catch (e: Exception) {
        Charsets.ISO_8859_1
    }
}
