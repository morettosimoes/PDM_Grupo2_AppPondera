package br.ufu.facom.pondera.data.repository

import br.ufu.facom.pondera.core.engine.EvaluationRunner
import br.ufu.facom.pondera.core.model.EvaluationReport
import br.ufu.facom.pondera.data.local.EvaluationDao
import br.ufu.facom.pondera.data.local.EvaluationEntity
import br.ufu.facom.pondera.data.mapper.EvaluationSnapshot
import br.ufu.facom.pondera.data.mapper.toInput
import br.ufu.facom.pondera.data.mapper.toSnapshot
import br.ufu.facom.pondera.domain.HistoryEntry
import br.ufu.facom.pondera.domain.HistoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Histórico local (RF11). Reabrir = recalcular de forma determinística a partir do snapshot salvo. */
class HistoryRepository(private val dao: EvaluationDao, private val json: Json) {

    suspend fun save(report: EvaluationReport): Long = withContext(Dispatchers.IO) {
        dao.insert(
            EvaluationEntity(
                createdAt = System.currentTimeMillis(),
                categoryName = report.input.categoryName,
                winnerName = report.topsis.results.first().product.name,
                consistencyRatio = report.ahp.consistencyRatio,
                snapshotJson = json.encodeToString(EvaluationSnapshot.serializer(), report.input.toSnapshot())
            )
        )
    }

    fun observeAll(): Flow<List<HistoryItem>> = dao.observeAll().map { list ->
        list.map { HistoryItem(it.id, it.createdAt, it.categoryName, it.winnerName, it.consistencyRatio) }
    }

    suspend fun get(id: Long): HistoryEntry? = withContext(Dispatchers.Default) {
        val e = dao.get(id) ?: return@withContext null
        val snapshot = json.decodeFromString(EvaluationSnapshot.serializer(), e.snapshotJson)
        HistoryEntry(e.id, e.createdAt, EvaluationRunner.run(snapshot.toInput()))
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) { dao.delete(id) }
}
