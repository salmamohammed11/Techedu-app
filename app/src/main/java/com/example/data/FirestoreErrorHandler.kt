package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

object FirestoreErrorHandler {

    fun handleFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String?,
        auth: FirebaseAuth = FirebaseAuth.getInstance()
    ): Nothing {
        val currentUser = auth.currentUser
        val providerDataArray = JSONArray()
        currentUser?.providerData?.forEach { info ->
            providerDataArray.put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("uid", info.uid)
                    put("displayName", info.displayName)
                    put("email", info.email)
                }
            )
        }

        val payload = JSONObject().apply {
            put("error", error.message ?: "Unknown Firestore error")
            put("operationType", operationType.name.lowercase())
            put("path", path ?: JSONObject.NULL)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", currentUser?.uid ?: JSONObject.NULL)
                    put("email", currentUser?.email ?: JSONObject.NULL)
                    put("emailVerified", currentUser?.isEmailVerified ?: false)
                    put("isAnonymous", currentUser?.isAnonymous ?: false)
                    put("tenantId", currentUser?.tenantId ?: JSONObject.NULL)
                    put("providerInfo", providerDataArray)
                }
            )
        }

        val jsonMessage = payload.toString()
        Log.e("FirestoreError", "Firestore Error: $jsonMessage", error)
        throw RuntimeException(jsonMessage, error)
    }
}
