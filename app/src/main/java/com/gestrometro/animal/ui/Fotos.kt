package com.gestrometro.animal.ui

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Manejo de las fotos del animal: se guardan dentro de la app (funciona sin internet). */
object Fotos {

    private fun carpeta(context: Context): File =
        File(context.filesDir, "fotos").apply { mkdirs() }

    fun nuevoArchivo(context: Context): File =
        File(carpeta(context), "animal_${System.currentTimeMillis()}.jpg")

    fun uriDe(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)

    /** Copia una imagen elegida de la galería a la carpeta privada de la app. */
    fun copiarDesdeGaleria(context: Context, origen: Uri): Uri? {
        return try {
            val destino = nuevoArchivo(context)
            context.contentResolver.openInputStream(origen)?.use { entrada ->
                destino.outputStream().use { salida -> entrada.copyTo(salida) }
            } ?: return null
            uriDe(context, destino)
        } catch (e: Exception) {
            null
        }
    }
}
