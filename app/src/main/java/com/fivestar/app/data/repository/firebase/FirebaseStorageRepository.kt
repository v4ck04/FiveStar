package com.fivestar.app.data.repository.firebase

import com.fivestar.app.data.repository.StorageRepository

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

/** Otpremanje video snimaka trenera na Firebase Storage (PREMIUM). */
class FirebaseStorageRepository(private val storage: FirebaseStorage) : StorageRepository {

    override suspend fun uploadVideo(clientId: String, uri: Uri, onProgress: (Float) -> Unit): String {
        val ref = storage.reference.child("videos/$clientId/${System.currentTimeMillis()}.mp4")
        ref.putFile(uri)
            .addOnProgressListener { onProgress(it.bytesTransferred.toFloat() / maxOf(1L, it.totalByteCount)) }
            .await()
        return ref.downloadUrl.await().toString()
    }
}
