package app.mangafold.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.mangafold.R
import app.mangafold.data.ReaderMode
import app.mangafold.domain.Spread
import app.mangafold.domain.SpreadLayout
import app.mangafold.ui.FoldState
import app.mangafold.ui.computeSplit
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * The full reader. Layout direction is forced LTR so RTL reading is explicit (`rtl` flag) rather than
 * accidentally mirrored by an Arabic UI locale.
 */
@Composable
fun ReaderScreen(
    vm: ReaderViewModel,
    fold: FoldState,
    onClose: () -> Unit,
    onHudVisible: (Boolean) -> Unit,
) {
    val state by vm.state.collectAsState()
    val settings by vm.settings.collectAsState()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            when (val s = state) {
                ReaderState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is ReaderState.Error -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.message, color = Color.White)
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
                }
                is ReaderState.Ready -> ReaderContent(vm, s, settings.readerMode, settings.readerRtl, settings.coverAlone, fold, onClose, onHudVisible)
            }
        }
    }
}

@Composable
private fun ReaderContent(
    vm: ReaderViewModel,
    s: ReaderState.Ready,
    userMode: ReaderMode,
    rtl: Boolean,
    coverAlone: Boolean,
    fold: FoldState,
    onClose: () -> Unit,
    onHudVisible: (Boolean) -> Unit,
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val unfolded = widthDp >= 600 // inner display of a Z Fold (or a tablet)
    // AUTO follows the fold state: inner screen -> facing pages, cover screen -> one page
    val mode = when (userMode) {
        ReaderMode.AUTO -> if (unfolded) ReaderMode.DOUBLE else ReaderMode.SINGLE
        else -> userMode
    }
    var hud by remember { mutableStateOf(true) }
    LaunchedEffect(hud) { onHudVisible(hud) }
    val toggleHud = { hud = !hud }
    var jumpTo by remember { mutableStateOf<Int?>(null) }
    val page by vm.page.collectAsState()

    // switching mode (fold/unfold, or the user's toggle) rebuilds the pager but keeps the current page
    androidx.compose.runtime.key(mode, coverAlone) {
        when (mode) {
            ReaderMode.WEBTOON -> WebtoonReader(vm, s.pageCount, jumpTo, toggleHud) { jumpTo = null }
            else -> PagedReader(vm, s.pageCount, mode == ReaderMode.DOUBLE, rtl, coverAlone, fold, jumpTo, toggleHud) { jumpTo = null }
        }
    }

    if (hud) {
        Column(
            Modifier.fillMaxWidth().background(Color(0xCC000000)).statusBarsPadding().padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White) }
                Text(s.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            ReaderBottomBar(
                page = page, pageCount = s.pageCount, rtl = rtl, mode = mode, userMode = userMode,
                onSeek = { jumpTo = it; vm.page.value = it },
                onMode = vm::setMode,
                onRtl = vm::setRtl,
            )
        }
    }
}

@Composable
private fun ReaderBottomBar(
    page: Int, pageCount: Int, rtl: Boolean, mode: ReaderMode, userMode: ReaderMode,
    onSeek: (Int) -> Unit, onMode: (ReaderMode) -> Unit, onRtl: (Boolean) -> Unit,
) {
    var drag by remember { mutableFloatStateOf(-1f) }
    Column(Modifier.fillMaxWidth().background(Color(0xCC000000)).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${(if (drag >= 0) drag.toInt() else page) + 1} / $pageCount", color = Color.White, modifier = Modifier.width(80.dp))
            // reversed slider while reading RTL: dragging towards the left advances
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Slider(
                    value = if (drag >= 0) drag else page.toFloat(),
                    onValueChange = { drag = it },
                    onValueChangeFinished = { if (drag >= 0) onSeek(drag.toInt().coerceIn(0, pageCount - 1)); drag = -1f },
                    valueRange = 0f..(pageCount - 1).coerceAtLeast(1).toFloat(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = userMode == ReaderMode.AUTO, onClick = { onMode(ReaderMode.AUTO) }, label = { Text(stringResource(R.string.mode_auto)) })
            FilterChip(selected = userMode == ReaderMode.DOUBLE, onClick = { onMode(ReaderMode.DOUBLE) },
                leadingIcon = { Icon(Icons.Filled.MenuBook, null) }, label = { Text(stringResource(R.string.mode_double)) })
            FilterChip(selected = userMode == ReaderMode.SINGLE, onClick = { onMode(ReaderMode.SINGLE) },
                leadingIcon = { Icon(Icons.Filled.Smartphone, null) }, label = { Text(stringResource(R.string.mode_single)) })
            FilterChip(selected = userMode == ReaderMode.WEBTOON, onClick = { onMode(ReaderMode.WEBTOON) },
                leadingIcon = { Icon(Icons.Filled.ViewStream, null) }, label = { Text(stringResource(R.string.mode_webtoon)) })
            Spacer(Modifier.weight(1f))
            FilterChip(selected = rtl, onClick = { onRtl(!rtl) }, label = { Text(stringResource(if (rtl) R.string.dir_rtl else R.string.dir_ltr)) })
        }
        if (userMode == ReaderMode.AUTO) {
            Text(stringResource(if (mode == ReaderMode.DOUBLE) R.string.auto_now_double else R.string.auto_now_single), color = Color.LightGray)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Paged (single / double spread)
// ---------------------------------------------------------------------------------------------

@Composable
private fun PagedReader(
    vm: ReaderViewModel,
    pageCount: Int,
    double: Boolean,
    rtl: Boolean,
    coverAlone: Boolean,
    fold: FoldState,
    jumpTo: Int?,
    onTap: () -> Unit,
    onJumpHandled: () -> Unit,
) {
    val spreads = remember(pageCount, double, coverAlone) { SpreadLayout.build(pageCount, double, coverAlone) }
    val startIndex = remember(spreads) { SpreadLayout.indexOfPage(spreads, vm.page.value) }
    val pager = rememberPagerState(initialPage = startIndex) { spreads.size }
    val zoom = remember { ZoomState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pager, spreads) {
        snapshotFlow { pager.settledPage }.distinctUntilChanged().collect { idx ->
            vm.page.value = spreads.getOrNull(idx)?.first ?: 0
            zoom.reset()
        }
    }
    LaunchedEffect(jumpTo) {
        if (jumpTo != null) {
            pager.scrollToPage(SpreadLayout.indexOfPage(spreads, jumpTo))
            onJumpHandled()
        }
    }

    HorizontalPager(
        state = pager,
        reverseLayout = rtl, // RTL: page 0 on the right, swipe left to advance
        userScrollEnabled = !zoom.isZoomed,
        beyondViewportPageCount = 1,
        modifier = Modifier.fillMaxSize(),
    ) { idx ->
        val idle = remember { ZoomState() }
        Box(Modifier.fillMaxSize()) {
            SpreadView(vm, spreads[idx], rtl, fold, if (pager.currentPage == idx) zoom else idle, onTap)
        }
    }
}

@Composable
private fun SpreadView(vm: ReaderViewModel, spread: Spread, rtl: Boolean, fold: FoldState, zoom: ZoomState, onTap: () -> Unit) {
    val density = LocalDensity.current.density
    BoxWithConstraints(Modifier.fillMaxSize().zoomable(zoom, onTap)) {
        val totalW = constraints.maxWidth
        val totalH = constraints.maxHeight
        var originX by remember { mutableFloatStateOf(0f) }
        if (spread.second == null) {
            PageImage(vm, spread.first, totalW, totalH, Alignment.Center, Modifier.fillMaxSize())
        } else {
            val (leftPage, rightPage) = SpreadLayout.slots(spread, rtl)
            val split = computeSplit(fold, originX, totalW, density, minPane = 150.dp, minGap = 0.dp)
            Row(Modifier.fillMaxSize().onGloballyPositioned { originX = it.positionInWindow().x }) {
                // hinge-aware gutter: facing pages butt against the crease instead of being cut by it
                if (split != null) {
                    PageImage(vm, leftPage!!, (split.left.value * density).toInt(), totalH, Alignment.CenterEnd, Modifier.width(split.left).fillMaxHeight())
                    Spacer(Modifier.width(split.gap))
                    PageImage(vm, rightPage!!, totalW - (split.left.value * density).toInt() - (split.gap.value * density).toInt(), totalH,
                        Alignment.CenterStart, Modifier.weight(1f).fillMaxHeight())
                } else {
                    PageImage(vm, leftPage!!, totalW / 2, totalH, Alignment.CenterEnd, Modifier.weight(1f).fillMaxHeight())
                    PageImage(vm, rightPage!!, totalW / 2, totalH, Alignment.CenterStart, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun PageImage(vm: ReaderViewModel, index: Int, maxW: Int, maxH: Int, alignment: Alignment, modifier: Modifier) {
    val w = maxW.coerceAtLeast(1)
    var bmp by remember(index, w) { mutableStateOf<Bitmap?>(vm.cached(index, w)) }
    LaunchedEffect(index, w, maxH) {
        if (bmp == null) bmp = vm.loadPage(index, w, maxH.coerceAtLeast(1))
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val b = bmp
        if (b == null) CircularProgressIndicator(Modifier.width(24.dp).height(24.dp), strokeWidth = 2.dp)
        else Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), alignment = alignment, contentScale = ContentScale.Fit)
    }
}

// ---------------------------------------------------------------------------------------------
// Continuous vertical scroll (webtoon / manhwa)
// ---------------------------------------------------------------------------------------------

@Composable
private fun WebtoonReader(vm: ReaderViewModel, pageCount: Int, jumpTo: Int?, onTap: () -> Unit, onJumpHandled: () -> Unit) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = vm.page.value.coerceIn(0, pageCount - 1))
    val zoom = remember { ZoomState() }
    val widthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() }

    LaunchedEffect(list) {
        snapshotFlow { list.firstVisibleItemIndex }.distinctUntilChanged().collect { vm.page.value = it }
    }
    LaunchedEffect(jumpTo) {
        if (jumpTo != null) { list.scrollToItem(jumpTo); onJumpHandled() }
    }
    LazyColumn(
        state = list,
        userScrollEnabled = !zoom.isZoomed,
        modifier = Modifier.fillMaxSize().zoomable(zoom, onTap),
    ) {
        items(pageCount) { i -> WebtoonPage(vm, i, widthPx) }
    }
}

@Composable
private fun WebtoonPage(vm: ReaderViewModel, index: Int, widthPx: Int) {
    var bmp by remember(index) { mutableStateOf(vm.cached(index, widthPx)) }
    var aspect by remember(index) { mutableFloatStateOf(0.7f) }
    LaunchedEffect(index) {
        if (bmp == null) {
            aspect = vm.aspect(index)
            bmp = vm.loadPage(index, widthPx, Int.MAX_VALUE / 4)
        }
    }
    val b = bmp
    if (b == null) {
        Box(Modifier.fillMaxWidth().padding(vertical = 0.dp).aspectRatioBox(aspect), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(strokeWidth = 2.dp)
        }
    } else {
        Image(b.asImageBitmap(), null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
    }
}

private fun Modifier.aspectRatioBox(ratio: Float): Modifier = this.aspectRatio(ratio)
