package com.example.data

import android.content.Context
import com.example.game.map.ObjMapLoader
import com.example.game.map.ObjMapMesh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream

object ObjMapRepository {

    const val BUNDLED_CS_ITALY_ASSET = "cs_italy.obj"

    @Volatile
    private var memoryCachedItalyMesh: ObjMapMesh? = null

    fun getCachedMeshIfLoaded(): ObjMapMesh? = memoryCachedItalyMesh

    suspend fun loadCsItalyMesh(
        context: Context,
        onProgress: (progress: Float, statusText: String) -> Unit = { _, _ -> }
    ): ObjMapMesh = withContext(Dispatchers.IO) {
        memoryCachedItalyMesh?.let { cached ->
            onProgress(1f, "Đã nạp xong bản đồ cs_italy")
            return@withContext cached
        }

        onProgress(0.25f, "Đang nạp mô hình 3D cs_italy từ bộ cài...")
        val mesh = BufferedInputStream(context.assets.open(BUNDLED_CS_ITALY_ASSET), 65536).use { inp ->
            onProgress(0.65f, "Đang phân tích lưới 3D & hệ thống va chạm...")
            ObjMapLoader.parse(inp)
        }
        memoryCachedItalyMesh = mesh
        onProgress(1f, "Hoàn tất!")
        mesh
    }
}
