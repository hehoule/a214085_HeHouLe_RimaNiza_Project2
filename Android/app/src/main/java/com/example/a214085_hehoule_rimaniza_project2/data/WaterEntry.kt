package com.example.a214085_hehoule_rimaniza_project2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// 实体对应数据库中的饮品表，每个对象是一行记录。
@Entity(tableName = "water_entries")
data class WaterEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val drinkName: String,
    val amountOz: Double
)
