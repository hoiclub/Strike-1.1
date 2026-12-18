package com.example.game.map

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.floor

/**
 * Triangle-mesh representation of a downloaded .obj map.
 * Holds:
 * - Normalized bounding box (scale = 1m per unit, bottom at minY = 0f)
 * - Packed triangle coordinates, normals, and per-triangle AABBs
 * - A 2D XZ Uniform Spatial Grid (CSR layout) for fast O(1) collision & raycast queries
 * - Interleaved OpenGL ES 2.0 vertex buffer (pos3, norm3, uv2)
 */
data class ObjMaterialBatch(
    val matCode: Int,
    val startVertex: Int,
    val vertexCount: Int
)

class ObjMapMesh(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float,
    val scaleApplied: Float,
    val triCount: Int,
    val triCoords: FloatArray,   // 9 floats per tri: ax,ay,az, bx,by,bz, cx,cy,cz
    val triNormals: FloatArray,  // 3 floats per tri: nx,ny,nz (unit face normal)
    val triBounds: FloatArray,   // 6 floats per tri: minX,maxX,minY,maxY,minZ,maxZ
    private val renderInterleaved: FloatArray,
    val materialBatches: List<ObjMaterialBatch> = emptyList(),
    private val paintingInterleaved: FloatArray = FloatArray(0),
    val paintingBatches: List<ObjMaterialBatch> = emptyList()
) {
    val vertexCount: Int = triCount * 3

    val cellSize: Float = 2.5f
    val gridMinX: Float = floor(minX / cellSize) * cellSize - cellSize
    val gridMinZ: Float = floor(minZ / cellSize) * cellSize - cellSize
    val gridCols: Int = (((maxX - gridMinX) / cellSize).toInt() + 3).coerceAtLeast(1)
    val gridRows: Int = (((maxZ - gridMinZ) / cellSize).toInt() + 3).coerceAtLeast(1)

    val cellOffsets: IntArray
    val cellTriIndices: IntArray

    private class StampState(size: Int) {
        val marks = IntArray(size)
        var token = 1
    }

    private val stampThreadLocal = ThreadLocal<StampState>()

    init {
        val cellCount = gridCols * gridRows
        val counts = IntArray(cellCount)

        for (t in 0 until triCount) {
            val bOff = t * 6
            val c0x = cellX(triBounds[bOff])
            val c1x = cellX(triBounds[bOff + 1])
            val c0z = cellZ(triBounds[bOff + 4])
            val c1z = cellZ(triBounds[bOff + 5])
            for (cz in c0z..c1z) {
                val rowBase = cz * gridCols
                for (cx in c0x..c1x) {
                    counts[rowBase + cx]++
                }
            }
        }

        val offsets = IntArray(cellCount + 1)
        var totalEntries = 0
        for (i in 0 until cellCount) {
            offsets[i] = totalEntries
            totalEntries += counts[i]
        }
        offsets[cellCount] = totalEntries

        val indices = IntArray(totalEntries)
        val writePos = offsets.copyOf()
        for (t in 0 until triCount) {
            val bOff = t * 6
            val c0x = cellX(triBounds[bOff])
            val c1x = cellX(triBounds[bOff + 1])
            val c0z = cellZ(triBounds[bOff + 4])
            val c1z = cellZ(triBounds[bOff + 5])
            for (cz in c0z..c1z) {
                val rowBase = cz * gridCols
                for (cx in c0x..c1x) {
                    val cellIdx = rowBase + cx
                    indices[writePos[cellIdx]++] = t
                }
            }
        }

        cellOffsets = offsets
        cellTriIndices = indices
    }

    fun cellX(x: Float): Int = floor((x - gridMinX) / cellSize).toInt().coerceIn(0, gridCols - 1)
    fun cellZ(z: Float): Int = floor((z - gridMinZ) / cellSize).toInt().coerceIn(0, gridRows - 1)

    fun nextQueryStamp(): Pair<IntArray, Int> {
        var state = stampThreadLocal.get()
        if (state == null) {
            state = StampState(triCount.coerceAtLeast(1))
            stampThreadLocal.set(state)
        }
        var tok = state.token + 1
        if (tok >= 1_000_000_000) {
            state.marks.fill(0)
            tok = 1
        }
        state.token = tok
        return state.marks to tok
    }

    fun createRenderBuffer(): FloatBuffer {
        return ByteBuffer.allocateDirect(renderInterleaved.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(renderInterleaved)
                position(0)
            }
    }

    fun createPaintingBuffer(): FloatBuffer? {
        if (paintingInterleaved.isEmpty()) return null
        return ByteBuffer.allocateDirect(paintingInterleaved.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(paintingInterleaved)
                position(0)
            }
    }

    companion object {
        const val OBJ_STRIDE_FLOATS = 12
        const val OBJ_STRIDE_BYTES = OBJ_STRIDE_FLOATS * 4
    }
}
