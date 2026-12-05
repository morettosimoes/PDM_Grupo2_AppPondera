package br.ufu.facom.pondera.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CatalogCacheEntity::class, EvaluationEntity::class], version = 1, exportSchema = false)
abstract class PonderaDatabase : RoomDatabase() {
    abstract fun catalogCacheDao(): CatalogCacheDao
    abstract fun evaluationDao(): EvaluationDao
}
