package com.gestrometro.animal.backup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Xml
import com.gestrometro.animal.data.Animal
import com.gestrometro.animal.domain.Especies
import com.gestrometro.animal.domain.aFecha
import com.gestrometro.animal.domain.aMillis
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedOutputStream
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class ArchivoNoValido(mensaje: String) : Exception(mensaje)

data class FilaImportada(val animal: Animal, val idOriginal: Long?)

data class Lectura(
    val filas: List<FilaImportada>,
    val errores: List<String>,
    val fotos: Map<Long, ByteArray>
)

/**
 * Respaldo en un documento Excel (.xlsx) escrito y leído sin librerías externas.
 * Hoja "Animales": una fila por animal (editable en Excel). Hoja "Fotos": las fotos en Base64 (no editar).
 */
object ExcelBackup {

    private const val HOJA_ANIMALES = "Animales"
    private const val HOJA_FOTOS = "Fotos"
    private const val TAM_TROZO = 30_000      // Excel admite hasta 32.767 caracteres por celda
    private const val LADO_MAX_FOTO = 800

    private const val H_ID = "ID"
    private const val H_ARETE = "Arete / Identificador"
    private const val H_NOMBRE = "Nombre"
    private const val H_ESPECIE = "Especie"
    private const val H_MONTA = "Fecha de monta"
    private const val H_PARTO = "Fecha probable de parto"
    private const val H_SERVICIO = "Tipo de servicio"
    private const val H_CORRAL = "Corral / Lote"
    private const val H_PESO = "Peso (kg)"
    private const val H_CC = "Condición corporal (1-5)"
    private const val H_NOTAS = "Notas"
    private const val H_ETIQUETAS = "Etiquetas"
    private const val H_COMPLICACIONES = "Complicaciones"
    private const val H_ESTADO = "Estado"
    private const val H_RECORDATORIO = "Recordatorio activo"
    private const val H_DIAS = "Días de anticipación"
    private const val H_REGISTRO = "Fecha de registro"
    private const val H_FOTO = "Tiene foto"

    private val ENCABEZADOS = listOf(
        H_ID, H_ARETE, H_NOMBRE, H_ESPECIE, H_MONTA, H_PARTO, H_SERVICIO, H_CORRAL, H_PESO, H_CC,
        H_NOTAS, H_ETIQUETAS, H_COMPLICACIONES, H_ESTADO, H_RECORDATORIO, H_DIAS, H_REGISTRO, H_FOTO
    )
    private val ANCHOS_ANIMALES = listOf(6, 22, 18, 16, 16, 20, 24, 14, 10, 14, 36, 22, 30, 14, 14, 14, 16, 10)

    // ---------------------------------------------------------------------------------------------
    // EXPORTAR
    // ---------------------------------------------------------------------------------------------

    fun exportar(context: Context, animales: List<Animal>, salida: OutputStream) {
        ZipOutputStream(BufferedOutputStream(salida)).use { zip ->
            fun parte(nombre: String, texto: String) {
                zip.putNextEntry(ZipEntry(nombre))
                zip.write(texto.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            parte("[Content_Types].xml", Plantillas.CONTENT_TYPES)
            parte("_rels/.rels", Plantillas.RELS)
            parte("xl/workbook.xml", Plantillas.WORKBOOK)
            parte("xl/_rels/workbook.xml.rels", Plantillas.WORKBOOK_RELS)
            parte("xl/styles.xml", Plantillas.STYLES)

            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            escribirHoja(zip, ANCHOS_ANIMALES, ENCABEZADOS, animales.asSequence().map { filaAnimal(it) })
            zip.closeEntry()

            val filasFotos = animales.asSequence()
                .filter { it.fotoUri != null }
                .flatMap { a ->
                    val bytes = fotoComprimida(context, a.fotoUri!!)
                    if (bytes == null) {
                        emptySequence<List<Any?>>()
                    } else {
                        val texto = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        texto.chunked(TAM_TROZO).mapIndexed { i, trozo -> listOf<Any?>(a.id, i + 1, trozo) }.asSequence()
                    }
                }
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet2.xml"))
            escribirHoja(zip, listOf(8, 8, 60), listOf("ID", "Parte", "Datos de la foto (Base64, no editar)"), filasFotos)
            zip.closeEntry()
        }
    }

    private fun filaAnimal(a: Animal): List<Any?> = listOf(
        a.id,
        a.areteIdNombre,
        a.nombre,
        a.especie,
        a.fechaMonta.aFecha().toString(),
        a.fechaProbableParto.aFecha().toString(),
        a.tipoServicio,
        a.corralNumero,
        a.peso,
        a.condicionCorporal,
        a.notas,
        a.etiquetas,
        a.complicaciones,
        if (a.estadoGestacion) "En gestación" else "Parida",
        if (a.recordatorioActivo) "Sí" else "No",
        a.diasAnticipacionRecordatorio,
        a.fechaRegistro.takeIf { it > 0 }?.aFecha()?.toString(),
        if (a.fotoUri != null) "Sí" else "No"
    )

    private fun escribirHoja(
        zip: ZipOutputStream,
        anchos: List<Int>,
        encabezados: List<String>,
        filas: Sequence<List<Any?>>
    ) {
        val w = BufferedWriter(OutputStreamWriter(zip, Charsets.UTF_8))
        w.write(Plantillas.HOJA_INICIO)
        w.write("<cols>")
        anchos.forEachIndexed { i, ancho ->
            w.write("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$ancho\" customWidth=\"1\"/>")
        }
        w.write("</cols><sheetData>")
        escribirFila(w, 1, encabezados, estilo = 1)
        var numero = 2
        for (fila in filas) escribirFila(w, numero++, fila, estilo = 0)
        w.write("</sheetData></worksheet>")
        w.flush() // no se cierra: cerraría el ZIP
    }

    private fun escribirFila(w: BufferedWriter, numero: Int, celdas: List<Any?>, estilo: Int) {
        w.write("<row r=\"$numero\">")
        celdas.forEachIndexed { i, valor ->
            val ref = nombreColumna(i) + numero
            when (valor) {
                null -> Unit
                is Number -> w.write("<c r=\"$ref\"><v>$valor</v></c>")
                else -> {
                    val s = if (estilo != 0) " s=\"$estilo\"" else ""
                    w.write("<c r=\"$ref\" t=\"inlineStr\"$s><is><t xml:space=\"preserve\">${escapar(valor.toString())}</t></is></c>")
                }
            }
        }
        w.write("</row>")
    }

    private fun nombreColumna(indice: Int): String {
        var n = indice
        val sb = StringBuilder()
        do {
            sb.insert(0, 'A' + (n % 26))
            n = n / 26 - 1
        } while (n >= 0)
        return sb.toString()
    }

    private fun escapar(texto: String): String {
        val sb = StringBuilder(texto.length + 16)
        for (c in texto) {
            when {
                c == '&' -> sb.append("&amp;")
                c == '<' -> sb.append("&lt;")
                c == '>' -> sb.append("&gt;")
                c == '"' -> sb.append("&quot;")
                c.code < 32 && c != '\n' && c != '\t' && c != '\r' -> Unit // caracteres no válidos en XML
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Foto reducida (máx. 800 px, JPEG) y con la orientación corregida; null si no se puede leer. */
    private fun fotoComprimida(context: Context, uriTexto: String): ByteArray? = try {
        val original = context.contentResolver.openInputStream(Uri.parse(uriTexto))?.use { it.readBytes() }
            ?: return null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(original, 0, original.size, limites)
        var muestreo = 1
        while (maxOf(limites.outWidth, limites.outHeight) / muestreo > LADO_MAX_FOTO * 2) muestreo *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestreo }
        var bitmap = BitmapFactory.decodeByteArray(original, 0, original.size, opciones) ?: return null

        val orientacion = ExifInterface(ByteArrayInputStream(original))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        val giro = when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val escala = LADO_MAX_FOTO.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (giro != 0f || escala < 1f) {
            val m = Matrix()
            if (escala < 1f) m.postScale(escala, escala)
            if (giro != 0f) m.postRotate(giro)
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
        }
        ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 78, it) }.toByteArray()
    } catch (e: Exception) {
        null
    }

    // ---------------------------------------------------------------------------------------------
    // IMPORTAR
    // ---------------------------------------------------------------------------------------------

    fun leer(context: Context, uri: Uri): Lectura {
        val temporal = File.createTempFile("respaldo", ".xlsx", context.cacheDir)
        try {
            val entrada = context.contentResolver.openInputStream(uri)
                ?: throw ArchivoNoValido("No se pudo abrir el archivo elegido.")
            entrada.use { i -> temporal.outputStream().use { o -> i.copyTo(o) } }

            val zip = try {
                ZipFile(temporal)
            } catch (e: Exception) {
                throw ArchivoNoValido("El archivo no es un documento de Excel (.xlsx) válido.")
            }
            return zip.use { leerZip(it) }
        } finally {
            temporal.delete()
        }
    }

    private fun leerZip(zip: ZipFile): Lectura {
        val rutas = try {
            rutasDeHojas(zip)
        } catch (e: Exception) {
            throw ArchivoNoValido("El archivo no tiene el formato de un respaldo de Gestrómetro Animal.")
        }
        val rutaAnimales = rutas[HOJA_ANIMALES]
            ?: throw ArchivoNoValido("No se encontró la hoja «Animales». Usa un archivo exportado desde Gestrómetro Animal.")

        val compartidas = zip.getEntry("xl/sharedStrings.xml")
            ?.let { e -> zip.getInputStream(e).use { leerCadenasCompartidas(it) } }
            ?: emptyList()

        val hojaAnimales = abrirHoja(zip, rutaAnimales, compartidas)
        if (hojaAnimales.isEmpty()) throw ArchivoNoValido("La hoja «Animales» está vacía.")

        val columnas = HashMap<String, Int>()
        hojaAnimales[0].forEach { (col, texto) -> columnas[texto.trim().lowercase()] = col }
        if (H_ARETE.lowercase() !in columnas || H_ESPECIE.lowercase() !in columnas || H_MONTA.lowercase() !in columnas) {
            throw ArchivoNoValido("Faltan columnas obligatorias (Arete / Identificador, Especie, Fecha de monta).")
        }

        val filas = ArrayList<FilaImportada>()
        val errores = ArrayList<String>()
        for (indice in 1 until hojaAnimales.size) {
            val celdas = hojaAnimales[indice]
            if (celdas.values.all { it.isBlank() }) continue
            val numero = indice + 1
            fun c(nombre: String): String = columnas[nombre.lowercase()]?.let { celdas[it] }?.trim().orEmpty()

            val arete = c(H_ARETE)
            val especie = c(H_ESPECIE)
            val monta = parsearFecha(c(H_MONTA))
            if (arete.isBlank()) { errores += "Fila $numero: falta el arete o identificador."; continue }
            if (especie.isBlank()) { errores += "Fila $numero: falta la especie."; continue }
            if (monta == null) { errores += "Fila $numero: la fecha de monta no es válida."; continue }
            val parto = parsearFecha(c(H_PARTO))
                ?: Especies.porNombre(especie)?.let { monta.plusDays(it.promedio.toLong()) }
            if (parto == null) { errores += "Fila $numero: falta la fecha probable de parto."; continue }

            val servicio = c(H_SERVICIO).takeIf { it in Animal.TIPOS_SERVICIO } ?: Animal.TIPO_NO_ESPECIFICADO
            val estado = c(H_ESTADO).lowercase()
            filas += FilaImportada(
                Animal(
                    areteIdNombre = arete,
                    nombre = c(H_NOMBRE).ifBlank { null },
                    especie = especie,
                    fechaMonta = monta.aMillis(),
                    fechaProbableParto = parto.aMillis(),
                    tipoServicio = servicio,
                    corralNumero = c(H_CORRAL).ifBlank { null },
                    peso = c(H_PESO).replace(',', '.').toDoubleOrNull(),
                    condicionCorporal = c(H_CC).toDoubleOrNull()?.toInt()?.takeIf { it in 1..5 },
                    notas = c(H_NOTAS).ifBlank { null },
                    etiquetas = c(H_ETIQUETAS).ifBlank { null },
                    complicaciones = c(H_COMPLICACIONES).ifBlank { null },
                    estadoGestacion = !estado.startsWith("parid"),
                    recordatorioActivo = c(H_RECORDATORIO).lowercase().let { it.isBlank() || it in SI },
                    diasAnticipacionRecordatorio = c(H_DIAS).toDoubleOrNull()?.toInt()?.coerceIn(1, 60) ?: 5,
                    fechaRegistro = (parsearFecha(c(H_REGISTRO)) ?: LocalDate.now()).aMillis()
                ),
                c(H_ID).toDoubleOrNull()?.toLong()
            )
        }

        return Lectura(filas, errores, leerFotos(zip, rutas[HOJA_FOTOS], compartidas))
    }

    private val SI = setOf("sí", "si", "s", "1", "true", "verdadero", "yes")

    private fun leerFotos(zip: ZipFile, ruta: String?, compartidas: List<String>): Map<Long, ByteArray> {
        if (ruta == null) return emptyMap()
        val partes = HashMap<Long, java.util.TreeMap<Int, String>>()
        val hoja = try { abrirHoja(zip, ruta, compartidas) } catch (e: Exception) { return emptyMap() }
        for (fila in hoja.drop(1)) {
            val id = fila[0]?.trim()?.toDoubleOrNull()?.toLong() ?: continue
            val parte = fila[1]?.trim()?.toDoubleOrNull()?.toInt() ?: continue
            val datos = fila[2]?.trim().orEmpty()
            if (datos.isNotEmpty()) partes.getOrPut(id) { java.util.TreeMap() }[parte] = datos
        }
        val resultado = HashMap<Long, ByteArray>()
        for ((id, trozos) in partes) {
            try {
                resultado[id] = Base64.decode(trozos.values.joinToString(""), Base64.DEFAULT)
            } catch (e: IllegalArgumentException) {
                // foto dañada: se ignora y el animal queda sin foto
            }
        }
        return resultado
    }

    /** Acepta 2026-12-20, 20/12/2026 y el número de serie de fecha de Excel (cuando Excel convierte la celda). */
    internal fun parsearFecha(texto: String): LocalDate? {
        val t = texto.trim()
        if (t.isEmpty()) return null
        Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})""").find(t)?.let {
            return runCatching { LocalDate.of(it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt()) }.getOrNull()
        }
        Regex("""^(\d{1,2})[/-](\d{1,2})[/-](\d{4})$""").find(t)?.let {
            return runCatching { LocalDate.of(it.groupValues[3].toInt(), it.groupValues[2].toInt(), it.groupValues[1].toInt()) }.getOrNull()
        }
        val serie = t.replace(',', '.').toDoubleOrNull() ?: return null
        return if (serie in 20_000.0..80_000.0) LocalDate.of(1899, 12, 30).plusDays(serie.toLong()) else null
    }

    // ---------- Lectura del XML de Excel ----------

    private fun abrirHoja(zip: ZipFile, ruta: String, compartidas: List<String>): List<Map<Int, String>> {
        val entrada = zip.getEntry(ruta) ?: throw ArchivoNoValido("El archivo está incompleto.")
        return zip.getInputStream(entrada).use { leerHoja(it, compartidas) }
    }

    private fun nombreLocal(p: XmlPullParser): String = (p.name ?: "").substringAfter(':')

    private fun atributo(p: XmlPullParser, nombre: String): String? {
        for (i in 0 until p.attributeCount) {
            if (p.getAttributeName(i).substringAfter(':') == nombre) return p.getAttributeValue(i)
        }
        return null
    }

    private fun nuevoParser(entrada: InputStream): XmlPullParser =
        Xml.newPullParser().also { it.setInput(entrada, "UTF-8") }

    /** Nombre de hoja -> ruta del XML dentro del .xlsx. */
    private fun rutasDeHojas(zip: ZipFile): Map<String, String> {
        val destinos = HashMap<String, String>()
        zip.getInputStream(zip.getEntry("xl/_rels/workbook.xml.rels")).use { entrada ->
            val p = nuevoParser(entrada)
            while (p.next() != XmlPullParser.END_DOCUMENT) {
                if (p.eventType == XmlPullParser.START_TAG && nombreLocal(p) == "Relationship") {
                    val id = atributo(p, "Id")
                    val destino = atributo(p, "Target")
                    if (id != null && destino != null) {
                        destinos[id] = if (destino.startsWith("/")) destino.drop(1) else "xl/$destino"
                    }
                }
            }
        }
        val rutas = HashMap<String, String>()
        zip.getInputStream(zip.getEntry("xl/workbook.xml")).use { entrada ->
            val p = nuevoParser(entrada)
            while (p.next() != XmlPullParser.END_DOCUMENT) {
                if (p.eventType == XmlPullParser.START_TAG && nombreLocal(p) == "sheet") {
                    val nombre = atributo(p, "name")
                    val id = atributo(p, "id")
                    if (nombre != null && id != null) destinos[id]?.let { rutas[nombre] = it }
                }
            }
        }
        return rutas
    }

    private fun leerCadenasCompartidas(entrada: InputStream): List<String> {
        val lista = ArrayList<String>()
        val p = nuevoParser(entrada)
        var actual: StringBuilder? = null
        var enT = false
        var enFonetico = false
        while (p.next() != XmlPullParser.END_DOCUMENT) {
            when (p.eventType) {
                XmlPullParser.START_TAG -> when (nombreLocal(p)) {
                    "si" -> actual = StringBuilder()
                    "rPh" -> enFonetico = true
                    "t" -> enT = true
                }
                XmlPullParser.TEXT -> if (enT && !enFonetico) actual?.append(p.text)
                XmlPullParser.END_TAG -> when (nombreLocal(p)) {
                    "t" -> enT = false
                    "rPh" -> enFonetico = false
                    "si" -> { lista += actual?.toString().orEmpty(); actual = null }
                }
            }
        }
        return lista
    }

    private fun indiceColumna(ref: String): Int {
        var n = 0
        for (c in ref) {
            if (c in 'A'..'Z') n = n * 26 + (c - 'A' + 1) else if (c in 'a'..'z') n = n * 26 + (c - 'a' + 1) else break
        }
        return n - 1
    }

    /** Devuelve las filas como mapas columna -> texto (celdas vacías omitidas). */
    private fun leerHoja(entrada: InputStream, compartidas: List<String>): List<Map<Int, String>> {
        val filas = ArrayList<Map<Int, String>>()
        val p = nuevoParser(entrada)
        var fila: HashMap<Int, String>? = null
        var siguiente = 0
        var columna = 0
        var tipo = ""
        var texto = StringBuilder()
        var enV = false
        var enIs = false
        var enT = false
        while (p.next() != XmlPullParser.END_DOCUMENT) {
            when (p.eventType) {
                XmlPullParser.START_TAG -> when (nombreLocal(p)) {
                    "row" -> { fila = HashMap(); siguiente = 0 }
                    "c" -> {
                        columna = atributo(p, "r")?.let { indiceColumna(it) } ?: siguiente
                        tipo = atributo(p, "t").orEmpty()
                        texto = StringBuilder()
                    }
                    "v" -> enV = true
                    "is" -> enIs = true
                    "t" -> if (enIs) enT = true
                }
                XmlPullParser.TEXT -> if (enV || enT) texto.append(p.text)
                XmlPullParser.END_TAG -> when (nombreLocal(p)) {
                    "v" -> enV = false
                    "t" -> enT = false
                    "is" -> enIs = false
                    "c" -> {
                        val valor = if (tipo == "s") {
                            texto.toString().trim().toIntOrNull()?.let { compartidas.getOrNull(it) }.orEmpty()
                        } else {
                            texto.toString()
                        }
                        if (valor.isNotEmpty()) fila?.put(columna, valor)
                        siguiente = columna + 1
                    }
                    "row" -> { fila?.let { filas += it }; fila = null }
                }
            }
        }
        return filas
    }
}
