
package edu.virginia.cs4720.fdu5py.ui.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import edu.virginia.cs4720.fdu5py.R

suspend fun getGoogleIdToken(context: Context): String {
    val credentialManager = CredentialManager.create(context)

    val googleOption =
        GetSignInWithGoogleOption.Builder(
            serverClientId = context.getString(
                R.string.default_web_client_id
            )
        ).build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleOption)
        .build()

    val result = credentialManager.getCredential(
        context = context,
        request = request
    )

    val credential = result.credential

    if (
        credential is CustomCredential &&
        credential.type ==
        GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        return GoogleIdTokenCredential
            .createFrom(credential.data)
            .idToken
    }

    error("Google did not return a valid ID token.")
}
