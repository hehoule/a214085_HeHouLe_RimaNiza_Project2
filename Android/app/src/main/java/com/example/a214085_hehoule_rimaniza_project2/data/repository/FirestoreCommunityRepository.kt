package com.example.a214085_hehoule_rimaniza_project2.data.repository

import android.content.Context
import com.example.a214085_hehoule_rimaniza_project2.BuildConfig
import com.example.a214085_hehoule_rimaniza_project2.data.CommunitySnapshot
import com.example.a214085_hehoule_rimaniza_project2.data.DevicePosition
import com.example.a214085_hehoule_rimaniza_project2.data.RefillPoint
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreCommunityRepository(context: Context) : CommunityRepository {
    private val app: FirebaseApp? = if (BuildConfig.FIREBASE_CONFIGURED)
        FirebaseApp.initializeApp(context.applicationContext) else null
    override val isConfigured: Boolean get() = app != null
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance(requireNotNull(app) { "Firebase is not configured" })
    private val database: FirebaseFirestore get() = FirebaseFirestore.getInstance(requireNotNull(app))

    override suspend fun signIn(): String = auth.currentUser?.uid
        ?: (auth.signInAnonymously().await().user?.uid ?: error("Sign-in did not return a user"))

    // 使用元数据区分缓存、待上传与服务器确认，不能把离线缓存当作上传成功。
    override fun observePoints(): Flow<CommunitySnapshot> = callbackFlow {
        val registration = database.collection("refill_points").orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                if (snapshot != null) {
                    val points = snapshot.documents.mapNotNull { row ->
                        val name = row.getString("name") ?: return@mapNotNull null
                        val owner = row.getString("ownerId") ?: return@mapNotNull null
                        val latitude = row.getDouble("latitude") ?: return@mapNotNull null
                        val longitude = row.getDouble("longitude") ?: return@mapNotNull null
                        RefillPoint(row.id, owner, name, row.getString("note").orEmpty(), latitude, longitude,
                            row.getTimestamp("updatedAt")?.toDate()?.time, row.metadata.hasPendingWrites())
                    }
                    trySend(CommunitySnapshot(points, snapshot.metadata.isFromCache))
                }
            }
        awaitClose { registration.remove() }
    }

    // 只上传用户明确同意分享的饮水点，不上传个人饮水记录。
    override suspend fun publish(id: String, name: String, note: String, position: DevicePosition) {
        val userId = signIn()
        database.collection("refill_points").document(id).set(mapOf(
            "ownerId" to userId, "name" to name, "note" to note,
            "latitude" to position.latitude, "longitude" to position.longitude,
            "updatedAt" to FieldValue.serverTimestamp()
        )).await()
    }
    override suspend fun delete(id: String) { database.collection("refill_points").document(id).delete().await() }
}
