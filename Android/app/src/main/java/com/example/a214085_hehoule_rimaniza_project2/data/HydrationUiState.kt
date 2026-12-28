package com.example.a214085_hehoule_rimaniza_project2.data

// 页面状态不直接写入数据库，统计由状态管理类根据数据库记录重新计算。
data class HydrationUiState(
    val entries: List<WaterEntry> = emptyList(),
    val dailyGoalOz: Double = 64.0,
    val cupSizeOz: Double = 8.0,
    val totalOz: Double = 0.0,
    val remainingOz: Double = 64.0,
    val progress: Float = 0f,
    val percent: Int = 0,
    val cupsRemaining: Int = 8,
    val goalReached: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val operationError: String? = null
)
