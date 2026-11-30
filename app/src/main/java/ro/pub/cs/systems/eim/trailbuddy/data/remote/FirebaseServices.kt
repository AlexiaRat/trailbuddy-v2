package ro.pub.cs.systems.eim.trailbuddy.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class FirebaseServices(context: Context) {
    val available: Boolean = FirebaseApp.getApps(context).isNotEmpty()

    val auth: FirebaseAuth by lazy { requireAvailable(); FirebaseAuth.getInstance() }
    val firestore: FirebaseFirestore by lazy { requireAvailable(); FirebaseFirestore.getInstance() }

    private fun requireAvailable() {
        if (!available) throw FirebaseNotConfiguredException()
    }
}

class FirebaseNotConfiguredException :
    IllegalStateException("Conturile nu sunt disponibile in aceasta versiune a aplicatiei.")

object Collections {
    const val USERS = "users"
    const val HIKES = "hikes"
    const val CHUNKS = "chunks"
}
