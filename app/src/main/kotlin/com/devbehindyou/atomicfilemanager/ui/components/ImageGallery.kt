package com.devbehindyou.atomicfilemanager.ui.components

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.devbehindyou.atomicfilemanager.AppContainer
import com.devbehindyou.atomicfilemanager.R
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicChip
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicShape
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.data.preview.ImagePreviewHelper
import com.devbehindyou.atomicfilemanager.data.preview.ImageProbe
import com.devbehindyou.atomicfilemanager.domain.model.FileError
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import com.devbehindyou.atomicfilemanager.domain.model.normalizedFileMime
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val DOUBLE_TAP_ZOOM = 2.5f
private const val ZOOM_STEP = 0.25f
private val filmstripTileWidth = 68.dp
private val filmstripTileHeight = 62.dp
private val filmstripThumbnailSize = 52.dp

/**
 * Swipes through the images of one folder (ALL_IN_ONE_PLAN.md 1.5). Each page pinches and
 * double-taps to zoom; while a page is zoomed, one-finger drags pan it instead of turning the page.
 */
@Composable
internal fun ImageGallery(
    images: List<FileNode>,
    startIndex: Int,
    container: AppContainer,
    onPageChange: (FileNode) -> Unit,
) {
    val pager = rememberPagerState(initialPage = startIndex) { images.size }
    var zoomedPage by remember { mutableIntStateOf(-1) }
    LaunchedEffect(pager, images) {
        snapshotFlow { pager.currentPage }.collect { page -> images.getOrNull(page)?.let(onPageChange) }
    }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().padding(bottom = AtomicSpacing.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s4),
    ) {
        ImageStage(Modifier.weight(1f)) {
            HorizontalPager(
                state = pager,
                userScrollEnabled = zoomedPage != pager.currentPage,
                beyondViewportPageCount = 1,
                key = { images[it].id.raw },
                modifier = Modifier.fillMaxSize().testTag("image_gallery"),
            ) { page ->
                ZoomableImage(
                    node = images[page],
                    container = container,
                    onZoomChange = { zoomed ->
                        if (page == pager.currentPage) zoomedPage = if (zoomed) page else -1
                    },
                    isActive = page == pager.currentPage,
                )
            }
            val page = pager.settledPage.coerceIn(images.indices)
            val announcement = stringResource(R.string.image_page_label, page + 1, images.size, images[page].name)
            AtomicText(
                Gallery.position(pager.currentPage, images.size),
                AtomicTextRole.MonoMeta,
                modifier =
                    Modifier.align(Alignment.TopStart)
                        .padding(AtomicSpacing.s8)
                        .background(Atomic.colors.surfaceInset, AtomicShape.lg)
                        .padding(horizontal = AtomicSpacing.s12, vertical = AtomicSpacing.s4)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = announcement
                        }
                        .testTag("image_gallery_position"),
            )
        }
        ImageFilmstrip(images, pager.currentPage) { page ->
            scope.launch {
                pager.scrollToPage(page)
            }
        }
    }
}

@Composable
internal fun ImageViewerStage(
    node: FileNode,
    container: AppContainer,
) {
    ImageStage(Modifier) { ZoomableImage(node, container) }
}

@Composable
private fun ImageStage(
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier.fillMaxSize()
                .background(Atomic.colors.background)
                .testTag("image_viewer_stage"),
        content = content,
    )
}

@Composable
private fun ImageFilmstrip(
    images: List<FileNode>,
    page: Int,
    onSelect: (Int) -> Unit,
) {
    val strip = rememberLazyListState(initialFirstVisibleItemIndex = page)
    LaunchedEffect(page, images.size) {
        val viewport = strip.layoutInfo
        val selectedVisible = viewport.visibleItemsInfo.any { it.index == page }
        val nextVisible =
            page == images.lastIndex ||
                viewport.visibleItemsInfo.any {
                    it.index == page + 1 && it.offset + it.size <= viewport.viewportEndOffset
                }
        if (!selectedVisible || !nextVisible) strip.scrollToItem(page)
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth().testTag("image_gallery_filmstrip"),
        state = strip,
        contentPadding = PaddingValues(horizontal = AtomicSpacing.s8),
        horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8, Alignment.CenterHorizontally),
    ) {
        itemsIndexed(images, key = { _, node -> node.id.raw }) { index, node ->
            val selected = index == page
            val label = "${node.name}, ${Gallery.position(index, images.size)}"
            Box(
                modifier =
                    Modifier.width(filmstripTileWidth).height(filmstripTileHeight)
                        .clip(AtomicShape.sm)
                        .background(Atomic.colors.surfaceInset)
                        .border(
                            AtomicSpacing.s2,
                            if (selected) Atomic.colors.accent else Atomic.colors.surfaceInset,
                            AtomicShape.sm,
                        )
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .semantics { contentDescription = label }
                        .testTag("image_gallery_thumbnail_$index"),
                contentAlignment = Alignment.Center,
            ) {
                FileThumbnail(node, size = filmstripThumbnailSize)
            }
        }
    }
}

/** One image with pinch, pan and double-tap zoom. Used alone, or as a page of [ImageGallery]. */
@Composable
internal fun ZoomableImage(
    node: FileNode,
    container: AppContainer,
    onZoomChange: (Boolean) -> Unit = {},
    isActive: Boolean = true,
) {
    val helper = container.imagePreviewHelper
    // A source revision owns its loading state and transforms before its first frame is drawn.
    // Restarting only produceState's producer would leave the previous bitmap in its remembered State.
    key(node.id, node.modifiedAt, node.size, helper) {
        var attempt by remember { mutableIntStateOf(0) }
        key(attempt) {
            LaunchedEffect(Unit) { onZoomChange(false) }
            if (Gallery.isGif(node)) {
                AnimatedGifImage(node, helper, isActive, onZoomChange, onRetry = { attempt++ })
            } else {
                ZoomableImageAttempt(node, helper, onZoomChange, isActive, onRetry = { attempt++ })
            }
        }
    }
}

@Composable
private fun ZoomableImageAttempt(
    node: FileNode,
    helper: ImagePreviewHelper,
    onZoomChange: (Boolean) -> Unit,
    isActive: Boolean,
    onRetry: () -> Unit,
) {
    var probe by remember { mutableStateOf<ImageProbe?>(null) }
    val decoded by produceState<FileResult<Bitmap>?>(null) {
        var metadata: ImageProbe? = null
        val loaded = helper.decodeViewerImage(node.id) { metadata = it }
        probe = metadata
        value = loaded
    }

    val bitmap =
        when (val result = decoded) {
            null -> {
                ViewerState(loading = true, error = null)
                return
            }
            is FileResult.Failure -> {
                ImageLoadError(result.error, onRetry)
                return
            }
            is FileResult.Success -> result.value
        }

    ZoomableStillImageSurface(
        node,
        Size(bitmap.width.toFloat(), bitmap.height.toFloat()),
        onZoomChange,
        isActive,
        probe?.takeIf { it.supportsRegions(node) && it.width > bitmap.width },
    ) { modifier ->
        Image(
            bitmap.asImageBitmap(),
            probe?.description ?: node.name,
            modifier = modifier,
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
internal fun ZoomableImageSurface(
    node: FileNode,
    imageSize: Size,
    onZoomChange: (Boolean) -> Unit,
    isActive: Boolean = true,
    content: @Composable (Modifier) -> Unit,
) {
    var transform by remember { mutableStateOf(ImageTransform()) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isActive, transform.scale) {
        if (isActive) onZoomChange(transform.scale > 1f)
    }

    fun updateTransform(
        start: ImageTransform,
        value: Float,
        focus: Offset,
        pan: Offset,
    ) {
        transform = ImageTransformGeometry.update(start, value, focus, pan, imageSize, viewport.toSize())
        onZoomChange(transform.scale > 1f)
    }
    Box(Modifier.fillMaxSize()) {
        ImageGestureSurface(
            node,
            transform,
            currentTransform = { transform },
            onViewportChange = { size ->
                viewport = size
                transform =
                    transform.copy(
                        offset =
                            ImageTransformGeometry.clamp(
                                transform.offset,
                                transform.scale,
                                imageSize,
                                size.toSize(),
                            ),
                    )
            },
            onTransform = ::updateTransform,
            content = content,
        )
        if (viewport.width > 0 && viewport.height > 0) {
            ImageZoomControls(
                transform.scale,
                minimumScale = 1f,
                onZoom = { zoom ->
                    updateTransform(transform, zoom, Offset(viewport.width / 2f, viewport.height / 2f), Offset.Zero)
                },
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun ZoomableStillImageSurface(
    node: FileNode,
    imageSize: Size,
    onZoomChange: (Boolean) -> Unit,
    isActive: Boolean,
    probe: ImageProbe?,
    content: @Composable (Modifier) -> Unit,
) {
    var view by rememberSaveable(stateSaver = ImageViewModes.Saver) { mutableStateOf(ImageViewState()) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }

    var available by remember(isActive) { mutableStateOf<Boolean?>(null) }
    val sourceScale =
        if (available == true && probe != null && viewport.width > 0 && viewport.height > 0) {
            maxOf(probe.width.toFloat() / viewport.width, probe.height.toFloat() / viewport.height)
        } else {
            null
        }
    val maximum = maxOf(ImageViewModes.MAX_SCALE, sourceScale ?: 1f)

    fun currentTransform(): ImageTransform = ImageViewModes.transform(view, imageSize, viewport.toSize(), maximum)

    fun updateTransform(
        start: ImageTransform,
        value: Float,
        focus: Offset,
        pan: Offset,
    ) {
        val viewportSize = viewport.toSize()
        val updated =
            ImageTransformGeometry.update(
                start,
                value,
                focus,
                pan,
                imageSize,
                viewportSize,
                minimumScale = ImageViewModes.minimumScale(imageSize, viewportSize),
                maximumScale = maximum,
            )
        view = ImageViewModes.custom(updated, imageSize, viewportSize)
        onZoomChange(updated.scale > 1f)
    }

    val transform = currentTransform()
    LaunchedEffect(isActive, transform.scale) {
        if (isActive) onZoomChange(transform.scale > 1f)
    }
    Column(Modifier.fillMaxSize().clipToBounds()) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            ImageGestureSurface(
                node,
                transform,
                currentTransform = ::currentTransform,
                onViewportChange = { viewport = it },
                onTransform = ::updateTransform,
                content = content,
            )
            if (isActive && probe != null) {
                ImageSourceTiles(node, probe, imageSize, viewport, transform) { ready ->
                    available = ready
                    if (!ready) view = ImageViewState()
                }
            }
            if (viewport.width > 0 && viewport.height > 0) {
                ImageZoomControls(
                    transform.scale,
                    minimumScale = ImageViewModes.minimumScale(imageSize, viewport.toSize()),
                    maximumScale = maximum,
                    onZoom = { zoom ->
                        updateTransform(
                            currentTransform(),
                            zoom,
                            Offset(viewport.width / 2f, viewport.height / 2f),
                            Offset.Zero,
                        )
                    },
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        // Reserve space for controls below the image so Fit screen can show the entire photo.
        ImageViewControls(
            view,
            imageSize,
            viewport.toSize(),
            sourceScale = sourceScale,
            onTransform = { scale, pan ->
                updateTransform(currentTransform(), scale, Offset(viewport.width / 2f, viewport.height / 2f), pan)
            },
            onSelect = { mode ->
                view = ImageViewState(mode)
                onZoomChange((ImageViewModes.scale(mode, imageSize, viewport.toSize()) ?: 1f) > 1f)
            },
            modifier = Modifier,
        )
        if (available == false) {
            AtomicText(stringResource(R.string.image_tiles_failed), AtomicTextRole.BodySecondary)
        }
    }
}

@Composable
private fun ImageGestureSurface(
    node: FileNode,
    transform: ImageTransform,
    currentTransform: () -> ImageTransform,
    onViewportChange: (IntSize) -> Unit,
    onTransform: (ImageTransform, Float, Offset, Offset) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag("image_gesture_canvas")
                .onSizeChanged(onViewportChange)
                .pointerInput(node.id) {
                    detectTapGestures(onDoubleTap = { tap ->
                        val start = currentTransform()
                        onTransform(start, if (start.scale > 1f) 1f else DOUBLE_TAP_ZOOM, tap, Offset.Zero)
                    })
                }
                .pointerInput(node.id) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var pinchStart: ImageTransform? = null
                        var pinchOrigin = Offset.Unspecified
                        var pinchZoom = 1f
                        var pinchPan = Offset.Zero
                        do {
                            val event = awaitPointerEvent()
                            val fingers = event.changes.count { it.pressed }
                            val pointerSetChanged = event.changes.any { it.pressed != it.previousPressed }
                            val current = currentTransform()
                            if (pointerSetChanged || fingers < 2) pinchStart = null
                            when {
                                fingers > 1 && !pointerSetChanged -> {
                                    // Start from the same focal point even while a letterboxed axis cannot yet pan.
                                    val start =
                                        pinchStart ?: current.also {
                                            pinchStart = it
                                            pinchOrigin = event.calculateCentroid(useCurrent = false)
                                            pinchZoom = 1f
                                            pinchPan = Offset.Zero
                                        }
                                    pinchZoom *= event.calculateZoom()
                                    pinchPan += event.calculatePan()
                                    onTransform(start, start.scale * pinchZoom, pinchOrigin, pinchPan)
                                }
                                fingers == 1 && current.scale > 1f && !pointerSetChanged -> {
                                    onTransform(
                                        current,
                                        current.scale,
                                        event.calculateCentroid(useCurrent = false),
                                        event.calculatePan(),
                                    )
                                }
                                else -> continue
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        content(
            Modifier.fillMaxSize().graphicsLayer(
                scaleX = transform.scale,
                scaleY = transform.scale,
                translationX = transform.offset.x,
                translationY = transform.offset.y,
            ),
        )
    }
}

@Composable
private fun ImageZoomControls(
    scale: Float,
    minimumScale: Float,
    onZoom: (Float) -> Unit,
    modifier: Modifier,
    maximumScale: Float = ImageViewModes.MAX_SCALE,
) {
    val zoomIn = stringResource(R.string.image_zoom_in)
    val zoomOut = stringResource(R.string.image_zoom_out)
    Row(
        modifier.padding(AtomicSpacing.s8).background(Atomic.colors.surfaceInset, AtomicShape.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AtomicButton(
            "−",
            onClick = { onZoom(scale - ZOOM_STEP) },
            modifier = Modifier.semantics { contentDescription = zoomOut }.testTag("image_zoom_out"),
            variant = AtomicButtonVariant.Text,
            enabled = scale > minimumScale,
        )
        AtomicText("${(scale * 100).roundToInt()}%", AtomicTextRole.MonoMeta)
        AtomicButton(
            "+",
            onClick = { onZoom(scale + ZOOM_STEP) },
            modifier = Modifier.semantics { contentDescription = zoomIn }.testTag("image_zoom_in"),
            variant = AtomicButtonVariant.Text,
            enabled = scale < maximumScale,
        )
    }
}

@Composable
private fun ImageViewControls(
    state: ImageViewState,
    image: Size,
    viewport: Size,
    sourceScale: Float?,
    onTransform: (Float, Offset) -> Unit,
    onSelect: (ImageViewMode) -> Unit,
    modifier: Modifier,
) {
    val widthAvailable = ImageViewModes.scale(ImageViewMode.FIT_WIDTH, image, viewport) != null
    val pixelsAvailable = ImageViewModes.scale(ImageViewMode.PREVIEW_PIXELS, image, viewport) != null
    val shownMode =
        if (state.mode != ImageViewMode.CUSTOM && ImageViewModes.scale(state.mode, image, viewport) == null) {
            ImageViewMode.FIT_SCREEN
        } else {
            state.mode
        }
    Column(modifier.fillMaxWidth().background(Atomic.colors.background.copy(alpha = 0.94f))) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AtomicSpacing.s8),
            horizontalArrangement = Arrangement.spacedBy(AtomicSpacing.s8),
        ) {
            AtomicChip(
                stringResource(R.string.image_view_fit),
                shownMode == ImageViewMode.FIT_SCREEN,
                onSelectedChange = { onSelect(ImageViewMode.FIT_SCREEN) },
                modifier = Modifier.testTag("image_mode_fit"),
            )
            AtomicChip(
                stringResource(R.string.image_view_width),
                shownMode == ImageViewMode.FIT_WIDTH,
                onSelectedChange = { onSelect(ImageViewMode.FIT_WIDTH) },
                enabled = widthAvailable,
                modifier = Modifier.testTag("image_mode_width"),
            )
            AtomicChip(
                stringResource(R.string.image_view_pixels),
                shownMode == ImageViewMode.PREVIEW_PIXELS,
                onSelectedChange = { onSelect(ImageViewMode.PREVIEW_PIXELS) },
                enabled = pixelsAvailable,
                modifier = Modifier.testTag("image_mode_pixels"),
            )
            if (sourceScale != null) {
                AtomicChip(
                    stringResource(R.string.image_view_source),
                    state.mode == ImageViewMode.CUSTOM && state.scale == sourceScale,
                    onSelectedChange = { onTransform(sourceScale, Offset.Zero) },
                    modifier = Modifier.testTag("image_mode_source"),
                )
            }
            val current = ImageViewModes.transform(state, image, viewport, maxOf(6f, sourceScale ?: 1f))
            if (current.scale > 1f) {
                val horizontal = Offset(viewport.width / 3f, 0f)
                val vertical = Offset(0f, viewport.height / 3f)
                PanButton(R.string.image_pan_left) { onTransform(current.scale, horizontal) }
                PanButton(R.string.image_pan_right) { onTransform(current.scale, -horizontal) }
                PanButton(R.string.image_pan_up) { onTransform(current.scale, vertical) }
                PanButton(R.string.image_pan_down) { onTransform(current.scale, -vertical) }
            }
        }
        if ((!widthAvailable || !pixelsAvailable) && viewport.width > 0f && viewport.height > 0f) {
            AtomicText(
                stringResource(R.string.image_view_zoom_limit),
                AtomicTextRole.BodySecondary,
                modifier = Modifier.padding(AtomicSpacing.s8).testTag("image_mode_limit"),
            )
        }
    }
}

@Composable
private fun PanButton(
    @StringRes label: Int,
    onClick: () -> Unit,
) {
    AtomicButton(stringResource(label), onClick = onClick, variant = AtomicButtonVariant.Text)
}

@Composable
internal fun ImageLoadError(
    error: FileError,
    onRetry: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(AtomicSpacing.s16),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s16, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AtomicText(stringResource(imageErrorMessage(error)), AtomicTextRole.BodySecondary)
        if (error.recoverable) AtomicButton(stringResource(R.string.action_retry), onClick = onRetry)
    }
}

@StringRes
private fun imageErrorMessage(error: FileError): Int =
    when (error) {
        is FileError.ProviderUnavailable, is FileError.StorageUnavailable -> R.string.image_load_storage_unavailable
        is FileError.PermissionDenied, is FileError.AccessDenied, FileError.PlatformRestricted ->
            R.string.image_load_access_denied
        is FileError.FileNotFound -> R.string.image_load_missing
        is FileError.UnsupportedFormat -> R.string.image_load_unsupported
        is FileError.FileTooLarge -> R.string.image_load_too_large
        FileError.OutOfMemory -> R.string.image_load_memory
        else -> R.string.image_load_failed
    }

/** Gallery rules; pure so they are unit-tested. */
internal object Gallery {
    fun isGif(node: FileNode): Boolean =
        !node.isDirectory &&
            (node.name.endsWith(".gif", ignoreCase = true) || normalizedFileMime(node.mimeType) == "image/gif")

    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif")

    fun isImage(node: FileNode): Boolean =
        !node.isDirectory &&
            (
                node.mimeType.orEmpty().lowercase().startsWith("image/") ||
                    node.name.substringAfterLast('.', "").lowercase() in imageExtensions
            )

    /**
     * The images to swipe through and where [opened] sits among them, in the order given.
     * [opened] is always included, even when [siblings] doesn't list it.
     */
    fun of(
        siblings: List<FileNode>,
        opened: FileNode,
    ): Pair<List<FileNode>, Int> {
        val images = siblings.filter(::isImage)
        val index = images.indexOfFirst { it.id == opened.id }
        return if (index >= 0) images to index else listOf(opened) to 0
    }

    /** Keeps a zoomed image's edge from being dragged inside the viewport. */
    fun clampPan(
        value: Float,
        scale: Float,
        extent: Float,
    ): Float {
        val limit = (scale - 1f).coerceAtLeast(0f) * extent / 2f
        return value.coerceIn(-limit, limit)
    }

    fun position(
        index: Int,
        count: Int,
    ): String = "${index + 1} of $count"
}
