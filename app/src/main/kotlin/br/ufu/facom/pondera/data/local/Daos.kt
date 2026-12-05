package br.ufu.facom.pondera.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogCacheDao {
    @Query("SELECT * FROM catalog_cache WHERE id = 1")
    suspend fun get(): CatalogCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CatalogCacheEntity)
}

@Dao
interface EvaluationDao {
    @Insert
    suspend fun insert(entity: EvaluationEntity): Long

    @Query("SELECT * FROM evaluations ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<EvaluationEntity>>

    @Query("SELECT * FROM evaluations WHERE id = :id")
    suspend fun get(id: Long): EvaluationEntity?

    @Query("DELETE FROM evaluations WHERE id = :id")
    suspend fun delete(id: Long)
}
