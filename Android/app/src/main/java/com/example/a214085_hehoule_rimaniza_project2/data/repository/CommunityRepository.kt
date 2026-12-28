package com.example.a214085_hehoule_rimaniza_project2.data.repository

import com.example.a214085_hehoule_rimaniza_project2.data.CommunitySnapshot
import com.example.a214085_hehoule_rimaniza_project2.data.DevicePosition
import kotlinx.coroutines.flow.Flow

interface CommunityRepository {
    val isConfigured: Boolean
    suspend fun signIn(): String
    fun observePoints(): Flow<CommunitySnapshot>
    suspend fun publish(id: String, name: String, note: String, position: DevicePosition)
    suspend fun delete(id: String)
}
