package com.emergent.stryker.data.api

import com.emergent.stryker.domain.OsintScan
import com.emergent.stryker.domain.OsintScanSummary
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class ScanRequest(val target: String)

@Serializable
data class ClassifyResponse(val target: String, val kind: String)

@Serializable
data class DeleteResponse(val deleted: Int)

interface OsintApi {
    @POST("api/osint/classify")
    suspend fun classify(@Body body: ScanRequest): ClassifyResponse

    @POST("api/osint/scan")
    suspend fun scan(@Body body: ScanRequest): OsintScan

    @GET("api/osint/history")
    suspend fun history(): List<OsintScanSummary>

    @GET("api/osint/scan/{id}")
    suspend fun get(@Path("id") id: String): OsintScan

    @DELETE("api/osint/scan/{id}")
    suspend fun delete(@Path("id") id: String): DeleteResponse
}
