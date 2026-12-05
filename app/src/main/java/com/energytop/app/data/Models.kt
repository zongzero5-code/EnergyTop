package com.energytop.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Напій з каталогу (штрихкод = унікальний ключ). */
@Entity(tableName = "drinks", indices = [Index("name")])
data class Drink(
    @PrimaryKey val barcode: String,
    val name: String,
    val brand: String,
    val imageUrl: String?,
    val addedAt: Long
)

/** Один зарахований скан банки. */
@Entity(tableName = "scans", indices = [Index("barcode"), Index("ts")])
data class ScanLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String,
    val ts: Long
)

/** Рядок топу напоїв за період. */
data class DrinkCount(
    val barcode: String,
    val name: String,
    val brand: String,
    val imageUrl: String?,
    val cnt: Int
)
