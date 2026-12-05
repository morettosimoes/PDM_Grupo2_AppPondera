package br.ufu.facom.pondera.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Cache do último catálogo remoto válido (texto JSON bruto). */
@Entity(tableName = "catalog_cache")
data class CatalogCacheEntity(
    @PrimaryKey val id: Int = 1,
    val json: String,
    val savedAt: Long
)

/** Histórico: campos de listagem + snapshot JSON completo para reproduzir a avaliação (RF11). */
@Entity(tableName = "evaluations")
data class EvaluationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val categoryName: String,
    val winnerName: String,
    val consistencyRatio: Double,
    val snapshotJson: String
)
