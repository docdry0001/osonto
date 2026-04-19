package com.emergent.stryker.data.repository

import com.emergent.stryker.data.api.ApiClientFactory
import com.emergent.stryker.data.api.OsintApi
import com.emergent.stryker.data.api.ScanRequest
import com.emergent.stryker.domain.OsintScan
import com.emergent.stryker.domain.OsintScanSummary
import com.emergent.stryker.osint.LocalOsintAgent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Abstract repository so the UI doesn't know whether data comes from a
 * remote backend or a local fallback agent.
 */
interface OsintRepository {
    suspend fun scan(target: String): OsintScan
    suspend fun history(): List<OsintScanSummary>
    suspend fun detail(id: String): OsintScan
    suspend fun delete(id: String): Int
}

class RemoteOsintRepository(
    private val baseUrlFlow: Flow<String>,
) : OsintRepository {

    private suspend fun api(): OsintApi {
        val url = baseUrlFlow.first()
        return ApiClientFactory.create(url)
    }

    override suspend fun scan(target: String): OsintScan = withContext(Dispatchers.IO) {
        try {
            api().scan(ScanRequest(target))
        } catch (t: Throwable) {
            // Graceful local fallback so the UI is never blocked by network.
            LocalOsintAgent.run(target)
        }
    }

    override suspend fun history(): List<OsintScanSummary> = withContext(Dispatchers.IO) {
        runCatching { api().history() }.getOrDefault(emptyList())
    }

    override suspend fun detail(id: String): OsintScan = withContext(Dispatchers.IO) {
        api().get(id)
    }

    override suspend fun delete(id: String): Int = withContext(Dispatchers.IO) {
        runCatching { api().delete(id).deleted }.getOrDefault(0)
    }
}
