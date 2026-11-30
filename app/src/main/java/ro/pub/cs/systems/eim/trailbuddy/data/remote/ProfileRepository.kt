package ro.pub.cs.systems.eim.trailbuddy.data.remote

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class ProfileRepository(private val firebase: FirebaseServices) {
    private val users get() = firebase.firestore.collection(Collections.USERS)

    suspend fun ensureProfile(user: UserSession) {
        val data = mapOf(
            "displayName" to user.displayName,
            "email" to user.email,
            "emailLower" to user.email?.lowercase(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        users.document(user.uid).set(data, SetOptions.merge()).await()
    }
}
