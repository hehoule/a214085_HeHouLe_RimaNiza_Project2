package com.example.a214085_hehoule_rimaniza_project2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// 固定编号只保存一份个人设置，重启后继续读取。
@Entity(tableName = "goal_settings")
data class GoalSettings(
    @PrimaryKey val id: Int = 1,
    val dailyGoalOz: Double = 64.0,
    val cupSizeOz: Double = 8.0
)
