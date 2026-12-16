package id.laporin.sync

import android.annotation.SuppressLint
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

object GoogleSignIn {
    /** Login Google lewat Credential Manager, lalu masuk ke Firebase. [context] harus Activity. */
    @SuppressLint("DiscouragedApi")
    suspend fun signIn(context: Context) {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        check(resId != 0) {
            "Login Google belum aktif di Firebase. Aktifkan Authentication → Google, lalu perbarui google-services.json."
        }
        val option = GetSignInWithGoogleOption.Builder(context.getString(resId)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val cred = CredentialManager.create(context).getCredential(context, request).credential
        check(cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Jenis login tidak dikenali"
        }
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }
}
