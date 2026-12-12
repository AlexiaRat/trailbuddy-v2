package ro.pub.cs.systems.eim.trailbuddy.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale

object Intents {
    fun openInMaps(latitude: Double, longitude: Double, label: String): Intent {
        val lat = String.format(Locale.ROOT, "%.6f", latitude)
        val lon = String.format(Locale.ROOT, "%.6f", longitude)
        return Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})"))
    }

    fun mapsLink(latitude: Double, longitude: Double): String =
        String.format(Locale.ROOT, "https://maps.google.com/?q=%.5f,%.5f", latitude, longitude)

    fun shareGpx(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/gpx+xml")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, "Exporta traseul GPX")
    }

    fun shareText(text: String): Intent =
        Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)

    fun launch(context: Context, intent: Intent) {
        if (!context.isActivityContext()) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "Nu exista o aplicatie care sa deschida asta.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun Context.isActivityContext(): Boolean {
        var current: Context? = this
        while (current != null) {
            if (current is Activity) return true
            current = (current as? ContextWrapper)?.baseContext
        }
        return false
    }
}
