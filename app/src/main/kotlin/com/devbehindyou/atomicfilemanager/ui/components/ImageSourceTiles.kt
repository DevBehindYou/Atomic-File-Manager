package com.devbehindyou.atomicfilemanager.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import com.devbehindyou.atomicfilemanager.data.preview.ImageProbe
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val TILE_EDGE = 512
private const val MIB = 1024 * 1024

internal data class SourceTile(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val sample: Int,
)

internal data class TileViewport(
    val origin: Offset,
    val scale: Float,
    val viewport: IntSize,
) {
    fun visible(width: Int, height: Int): List<SourceTile> {
        if (viewport.width <= 0 || viewport.height <= 0 || scale <= 0f || !scale.isFinite()) return emptyList()
        var sample = 1
        while (sample < 65536 && scale * sample <= 0.5f) sample *= 2
        val step = sample * TILE_EDGE
        val firstX = (-origin.x / scale).toInt().coerceAtLeast(0) / step * step
        val firstY = (-origin.y / scale).toInt().coerceAtLeast(0) / step * step
        val endX = ceil((viewport.width - origin.x) / scale).toInt().coerceAtMost(width)
        val endY = ceil((viewport.height - origin.y) / scale).toInt().coerceAtMost(height)
        return buildList {
            for (y in firstY until endY step step) {
                for (x in firstX until endX step step) {
                    add(SourceTile(x, y, minOf(width, x + step), minOf(height, y + step), sample))
                }
            }
        }
    }
}

private data class TileFrame(
    val sample: Int,
    val bitmaps: Map<SourceTile, Bitmap>,
)

/** Only one worker owns the decoder and cache. Eviction must never recycle a frame still on screen. */
private class RegionCache(
    private val decoder: BitmapRegionDecoder,
) {
    private val byteLimit = (Runtime.getRuntime().maxMemory() / 8).coerceIn(4L * MIB, 40L * MIB).toInt()
    private val cache =
        object : LruCache<SourceTile, Bitmap>(byteLimit) {
            override fun sizeOf(
                key: SourceTile,
                value: Bitmap,
            ) = value.allocationByteCount
        }

    suspend fun frame(tiles: List<SourceTile>): TileFrame? {
        if (tiles.isEmpty()) return null
        var bytes = 0L
        val images =
            tiles.associateWith { tile ->
                currentCoroutineContext().ensureActive()
                val bitmap = cache.get(tile) ?: decode(tile).also { cache.put(tile, it) }
                bytes += bitmap.allocationByteCount
                if (bytes > byteLimit) throw IOException("Viewport exceeds the tile cache")
                bitmap
            }
        return TileFrame(tiles.first().sample, images)
    }

    private fun decode(tile: SourceTile): Bitmap {
        val region = Rect(tile.left, tile.top, tile.right, tile.bottom)
        val options =
            BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inSampleSize = tile.sample
            }
        return decoder.decodeRegion(region, options) ?: throw IOException("Region decode failed")
    }
}

/** Restrict raw coordinates to upright images and directly readable, revision-matched local files. */
internal fun ImageProbe.supportsRegions(node: FileNode) =
    node.id.raw.startsWith("file:") &&
        node.modifiedAt > 0 &&
        node.size in 1L..64L * MIB &&
        orientation in 0..1 &&
        type in setOf("image/jpeg", "image/png", "image/webp")

@Suppress("DEPRECATION")
private fun openRegions(
    node: FileNode,
    probe: ImageProbe,
): BitmapRegionDecoder? {
    val file = File(node.id.raw.removePrefix("file:"))
    if (file.length() != node.size || file.lastModified() != node.modifiedAt) return null
    val decoder = BitmapRegionDecoder.newInstance(file.absolutePath, false) ?: return null
    if (decoder.width == probe.width && decoder.height == probe.height) return decoder
    decoder.recycle()
    return null
}

@Composable
internal fun ImageSourceTiles(
    node: FileNode,
    probe: ImageProbe,
    preview: Size,
    viewport: IntSize,
    transform: ImageTransform,
    onAvailable: (Boolean) -> Unit,
) {
    val source = Size(probe.width.toFloat(), probe.height.toFloat())
    val fitted = ImageTransformGeometry.fittedSize(source, viewport.toSize())
    val ratio = fitted.width * transform.scale / source.width
    val origin = viewport.toSize().center + transform.offset - Offset(source.width, source.height) * (ratio / 2f)
    val window = TileViewport(origin, ratio, viewport)
    val visible =
        if (ratio * source.width > preview.width) window.visible(probe.width, probe.height) else emptyList()
    val request by rememberUpdatedState(visible)
    var frame by remember { mutableStateOf<TileFrame?>(null) }
    LaunchedEffect(node, probe) {
        try {
            withContext(Dispatchers.IO) {
                val decoder = openRegions(node, probe) ?: return@withContext
                try {
                    val cache = RegionCache(decoder)
                    withContext(Dispatchers.Main) { onAvailable(true) }
                    snapshotFlow { request }.collectLatest { tiles ->
                        val next = cache.frame(tiles)
                        withContext(Dispatchers.Main) { frame = next }
                    }
                } finally {
                    decoder.recycle()
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            frame = null
            onAvailable(false)
        } catch (_: OutOfMemoryError) {
            frame = null
            onAvailable(false)
        }
    }
    val loaded = frame ?: return
    if (visible.firstOrNull()?.sample != loaded.sample) return
    Canvas(Modifier.fillMaxSize().testTag("image_source_tiles")) {
        for ((tile, bitmap) in loaded.bitmaps) {
            val left = (origin.x + tile.left * ratio).roundToInt()
            val top = (origin.y + tile.top * ratio).roundToInt()
            val width = (origin.x + tile.right * ratio).roundToInt() - left
            val height = (origin.y + tile.bottom * ratio).roundToInt() - top
            if (width > 0 && height > 0) {
                drawImage(
                    bitmap.asImageBitmap(),
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(width, height),
                    filterQuality = if (ratio == 1f) FilterQuality.None else FilterQuality.Low,
                )
            }
        }
    }
}
