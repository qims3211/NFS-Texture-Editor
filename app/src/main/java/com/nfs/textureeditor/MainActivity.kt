package com.nfs.textureeditor

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.provider.OpenableColumns
import java.io.BufferedInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var details: TextView
    private val pickFile = 4101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(13, 22, 35)
        window.navigationBarColor = Color.rgb(13, 22, 35)
        buildUi()
    }

    private fun buildUi() {
        val bg = Color.rgb(13, 22, 35)
        val panel = Color.rgb(25, 39, 57)
        val white = Color.rgb(238, 243, 249)
        val muted = Color.rgb(166, 183, 202)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 24)
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 16)
        }
        val title = TextView(this).apply {
            text = "NFS TEXTURE EDITOR"
            textSize = 22f
            setTextColor(white)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "Native Android • Offline • Alpha 0.1.0"
            textSize = 13f
            setTextColor(muted)
            setPadding(0, 6, 0, 22)
        }
        val open = Button(this).apply {
            text = "OPEN GAME FILE"
            isAllCaps = false
            setOnClickListener {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                startActivityForResult(i, pickFile)
            }
        }
        status = TextView(this).apply {
            text = "No file selected"
            textSize = 16f
            setTextColor(white)
            setPadding(0, 20, 0, 8)
        }
        details = TextView(this).apply {
            text = "Select a .BIN, .TPK, .DDS or other game file to inspect its header. This alpha build does not modify files yet."
            textSize = 14f
            setTextColor(muted)
            setPadding(16, 16, 16, 16)
            setBackgroundColor(panel)
        }
        val note = TextView(this).apply {
            text = "\nSUPPORTED INSPECTION\n• DDS header and dimensions\n• TPK/BIN signature detection\n• File size and basic metadata\n\nEDITING STATUS\nTexture import, EA HUFF decompression and safe TPK rebuilding are not enabled in this prototype. Original files are never changed."
            textSize = 13f
            setTextColor(muted)
            setPadding(0, 22, 0, 10)
        }
        content.addView(title)
        content.addView(subtitle)
        content.addView(open)
        content.addView(status)
        content.addView(details)
        content.addView(note)
        scroll.addView(content)
        page.addView(scroll)
        setContentView(page)
    }

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickFile || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) { }
        inspect(uri)
    }

    private fun inspect(uri: Uri) {
        val name = queryName(uri) ?: (uri.lastPathSegment ?: "Selected file")
        val bytes = contentResolver.openInputStream(uri)?.use { input ->
            BufferedInputStream(input).use { it.readNBytes(1024 * 1024) }
        } ?: throw IllegalStateException("Cannot read selected file")
        val size = querySize(uri)
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val signature = bytes.take(16).joinToString(" ") { "%02X".format(it) }
        val report = when {
            bytes.size >= 128 && String(bytes, 0, 4, Charsets.US_ASCII) == "DDS " -> inspectDds(bytes)
            bytes.size >= 4 && String(bytes, 0, 3, Charsets.US_ASCII) == "TPK" ->
                "Detected signature: TPK\nTPK parser: not yet implemented"
            bytes.size >= 4 && String(bytes, 0, 3, Charsets.US_ASCII) == "BIN" ->
                "Detected text signature: BIN\nThis is not sufficient to identify the BIN subtype."
            ext == "bin" || ext == "tpk" ->
                "Extension: .$ext\nNo known plain-text signature at file start. NFS containers may have headers or compressed blocks."
            else -> "Extension: ${if (ext.isBlank()) "(none)" else ".$ext"}\nNo supported signature recognized."
        }
        runOnUiThread {
            status.text = name
            details.text = buildString {
                append(report)
                append("\n\nFile size: ${size?.let { formatSize(it) } ?: "unknown"}")
                append("\nRead bytes: ${bytes.size}")
                append("\nFirst bytes: $signature")
                append("\n\nSafety: read-only inspection; source file was not modified.")
            }
        }
    }

    private fun inspectDds(b: ByteArray): String {
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        val height = bb.getInt(12)
        val width = bb.getInt(16)
        val flags = bb.getInt(80)
        val fourCC = String(b.copyOfRange(84, 88), Charsets.US_ASCII)
        val rgbBits = bb.getInt(88)
        val mipmaps = bb.getInt(28).coerceAtLeast(1)
        val format = when {
            fourCC == "DXT1" -> "DXT1 / BC1"
            fourCC == "DXT3" -> "DXT3 / BC2"
            fourCC == "DXT5" -> "DXT5 / BC3"
            fourCC == "DX10" -> "DX10 extended format"
            fourCC.trim('\u0000').isNotEmpty() -> fourCC
            rgbBits == 32 -> "Uncompressed 32-bit RGB(A)"
            rgbBits == 24 -> "Uncompressed 24-bit RGB"
            rgbBits == 8 -> "8-bit indexed/paletted candidate"
            else -> "Unknown / indexed candidate"
        }
        return "Detected: DirectDraw Surface (DDS)\nDimensions: ${width} × ${height}\nPixel format: $format\nMip levels: $mipmaps"
    }

    private fun queryName(uri: Uri): String? =
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    private fun querySize(uri: Uri): Long? =
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }

    private fun formatSize(n: Long): String = when {
        n >= 1024L * 1024L -> String.format(Locale.US, "%.2f MiB", n / 1048576.0)
        n >= 1024L -> String.format(Locale.US, "%.1f KiB", n / 1024.0)
        else -> "$n bytes"
    }
}
