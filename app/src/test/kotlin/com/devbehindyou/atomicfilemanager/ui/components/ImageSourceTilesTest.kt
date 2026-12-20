package com.devbehindyou.atomicfilemanager.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.devbehindyou.atomicfilemanager.data.preview.previewEdge
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ImageSourceTilesTest {
    @Test
    fun partialEdgesAreClippedAndOffscreenTilesExcluded() {
        val window = TileViewport(Offset(-512f, -512f), 1f, IntSize(512, 512))
        assertEquals(listOf(SourceTile(512, 512, 900, 700, 1)), window.visible(900, 700))
    }

    @Test
    fun sampleStepTracksZoomWithoutGaps() {
        val window = TileViewport(Offset.Zero, 0.25f, IntSize(513, 256))
        assertEquals(
            listOf(SourceTile(0, 0, 2048, 2048, 4), SourceTile(2048, 0, 4096, 2048, 4)),
            window.visible(4096, 4096),
        )
    }

    @Test
    fun budgetUsesTheAvailableHeapClass() {
        assertEquals(1024, previewEdge(64L shl 20))
        assertEquals(1536, previewEdge(128L shl 20))
        assertEquals(2048, previewEdge(256L shl 20))
    }
}
