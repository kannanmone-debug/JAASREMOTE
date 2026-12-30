package com.example.jaasremote.ui.screens.apps

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.jaasremote.domain.model.AppLibraryFilter
import com.example.jaasremote.domain.model.AppLibrarySort
import com.example.jaasremote.domain.model.AppLibraryViewMode
import com.example.jaasremote.domain.model.CompanionConnectionStatus
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.components.AdaptiveSurfaceBox
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.TvAppIconView
import com.example.ui.theme.JaasTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.DateFormat
import java.util.Date

@Composable
fun AppLibraryScreen(
    onBack: () -> Unit,
    viewModel: AppLibraryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showPairingDialog by remember { mutableStateOf(false) }
    var showSetupGuide by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    val colors = JaasTheme.colors
    val isGlass = uiState.settings.uiStyle == UiStyle.LIQUID_GLASS
    val hazeState = rememberHazeState()
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val surfaceStyle = remember(isGlass, hazeState, supportsBlur) {
        RemoteSurfaceStyle(isGlass = isGlass, hazeState = hazeState, supportsHardwareBlur = supportsBlur)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.surface,
                    contentColor = colors.textPrimary,
                    actionColor = colors.accent,
                    shape = RoundedCornerShape(16.dp),
                )
            }
        },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize().background(if (isGlass) colors.glass.backdropBase else colors.background)) {
            if (isGlass) {
                Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
                    if (colors.isDark) {
                        AsyncImage(
                            model = R.drawable.img_liquid_glass_bg,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFF4F7FF),
                                            colors.glass.backdropBase,
                                            Color(0xFFE7EEFC),
                                        ),
                                    ),
                                ),
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    colors.glass.ambientA.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.2f, size.height * 0.2f),
                                radius = size.minDimension * 0.7f,
                            ),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    colors.glass.ambientB.copy(alpha = if (colors.isDark) 0.22f else 0.18f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.7f),
                                radius = size.minDimension * 0.7f,
                            ),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.buttonSurface.copy(alpha = if (isGlass) (if (colors.isDark) 0.55f else 0.85f) else 1f))
                                .border(1.dp, if (isGlass) colors.glass.borderTop else colors.buttonBorder, CircleShape)
                                .testTag("apps_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back_nav),
                                tint = colors.textPrimary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.p3_apps_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { showManualDialog = true },
                            modifier = Modifier.size(48.dp).testTag("apps_manual_add_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.p3_manual_add), tint = colors.textPrimary)
                        }
                        IconButton(
                            onClick = { showSetupGuide = true },
                            modifier = Modifier.size(48.dp).testTag("apps_help_button"),
                        ) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = stringResource(R.string.p3_setup_guide), tint = colors.textSecondary)
                        }
                        IconButton(
                            onClick = viewModel::toggleViewMode,
                            modifier = Modifier.size(48.dp).testTag("apps_view_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (uiState.viewMode == AppLibraryViewMode.GRID) {
                                    Icons.AutoMirrored.Rounded.ViewList
                                } else {
                                    Icons.Rounded.GridView
                                },
                                contentDescription = "Toggle grid or list view",
                                tint = colors.accent,
                            )
                        }
                    }
                }

                // Companion Status Banner
                CompanionStatusCard(
                    uiState = uiState,
                    surfaceStyle = surfaceStyle,
                    onPair = {
                        viewModel.clearPairingError()
                        showPairingDialog = true
                    },
                    onRefresh = { viewModel.refreshApps(forceRefresh = true) },
                )

                // Search Bar + Sort toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = { Text(stringResource(R.string.p3_search_hint), color = colors.textSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.buttonBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedContainerColor = colors.surface.copy(alpha = if (isGlass) (if (colors.isDark) 0.72f else 0.90f) else 1f),
                            unfocusedContainerColor = colors.surface.copy(alpha = if (isGlass) (if (colors.isDark) 0.56f else 0.78f) else 1f),
                            cursorColor = colors.accent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apps_search_input"),
                    )

                    IconButton(
                        onClick = {
                            val next = if (uiState.sort == AppLibrarySort.ALPHABETICAL) {
                                AppLibrarySort.RECENTLY_ADDED
                            } else {
                                AppLibrarySort.ALPHABETICAL
                            }
                            viewModel.setSort(next)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.buttonSurface.copy(alpha = if (isGlass) (if (colors.isDark) 0.55f else 0.85f) else 1f))
                            .border(1.dp, if (isGlass) colors.glass.borderTop else colors.buttonBorder, RoundedCornerShape(16.dp))
                            .testTag("apps_sort_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort: ${uiState.sort.label}",
                            tint = if (uiState.sort == AppLibrarySort.RECENTLY_ADDED) colors.accent else colors.textPrimary,
                        )
                    }
                }

                // Filter Chips: All Apps · Favourites · Hidden
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppLibraryFilter.entries.forEach { filter ->
                        val selected = uiState.filter == filter
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (selected) {
                                        if (colors.isDark) colors.accent.copy(alpha = 0.22f) else colors.accentContainer
                                    } else {
                                        colors.buttonSurface.copy(alpha = if (isGlass) (if (colors.isDark) 0.5f else 0.80f) else 1f)
                                    },
                                )
                                .border(1.dp, if (selected) colors.accent else colors.buttonBorder, RoundedCornerShape(18.dp))
                                .clickable { viewModel.setFilter(filter) }
                                .testTag("apps_filter_${filter.name.lowercase()}"),
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Main Content: Loading / Empty / Grid / List
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        uiState.isRefreshing && uiState.allApps.isEmpty() -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = colors.accent)
                                Text("Scanning installed TV apps…", color = colors.textSecondary)
                            }
                        }

                        uiState.visibleApps.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = if (uiState.allApps.isEmpty()) {
                                        stringResource(R.string.p3_empty_unpaired)
                                    } else {
                                        stringResource(R.string.p3_empty_search)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                if (!uiState.companionState.isPaired) {
                                    Button(
                                        onClick = { showPairingDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accent,
                                            contentColor = colors.onAccent,
                                        ),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text(stringResource(R.string.p3_pair_companion))
                                    }
                                }
                            }
                        }

                        uiState.viewMode == AppLibraryViewMode.GRID -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                modifier = Modifier.fillMaxSize().testTag("apps_grid"),
                            ) {
                                items(uiState.visibleApps, key = { it.packageName }) { app ->
                                    TvAppGridCard(
                                        app = app,
                                        isLaunching = uiState.launchingPackage == app.packageName,
                                        surfaceStyle = surfaceStyle,
                                        onLaunch = { viewModel.launchApp(app) },
                                        onToggleFavorite = { viewModel.toggleFavorite(app) },
                                        onToggleHidden = { viewModel.setHidden(app, !app.isHidden) },
                                    )
                                }
                            }
                        }

                        else -> {
                            val showOrderButtons = uiState.filter == AppLibraryFilter.FAVORITES
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                modifier = Modifier.fillMaxSize().testTag("apps_list"),
                            ) {
                                items(uiState.visibleApps, key = { it.packageName }) { app ->
                                    TvAppListRow(
                                        app = app,
                                        isLaunching = uiState.launchingPackage == app.packageName,
                                        showOrderButtons = showOrderButtons,
                                        surfaceStyle = surfaceStyle,
                                        onLaunch = { viewModel.launchApp(app) },
                                        onToggleFavorite = { viewModel.toggleFavorite(app) },
                                        onToggleHidden = { viewModel.setHidden(app, !app.isHidden) },
                                        onMoveUp = { viewModel.moveFavorite(app, -1) },
                                        onMoveDown = { viewModel.moveFavorite(app, 1) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPairingDialog) {
        CompanionPairingDialog(
            defaultHost = uiState.selectedDevice?.host.orEmpty(),
            companionState = uiState.companionState,
            discovered = uiState.discoveredCompanions,
            isScanning = uiState.isDiscoveringCompanions,
            isPairing = uiState.isPairing,
            errorMessage = uiState.pairingError,
            onStartScan = viewModel::startCompanionScan,
            onStopScan = viewModel::stopCompanionScan,
            onPair = { host, port, code ->
                viewModel.pairCompanion(host, port, code) { showPairingDialog = false }
            },
            onDisconnect = viewModel::disconnectCompanion,
            onForget = viewModel::forgetCompanion,
            onDismiss = { showPairingDialog = false },
        )
    }

    if (showSetupGuide) {
        AlertDialog(
            onDismissRequest = { showSetupGuide = false },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.p3_setup_guide), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.p3_setup_instructions), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { showSetupGuide = false }) { Text("Done", color = colors.accent) }
            },
        )
    }

    if (showManualDialog) {
        ManualPackageDialog(
            onAdd = { pkg, label ->
                viewModel.addManualShortcut(pkg, label) { showManualDialog = false }
            },
            onDismiss = { showManualDialog = false },
        )
    }
}

@Composable
private fun CompanionStatusCard(
    uiState: AppLibraryUiState,
    surfaceStyle: RemoteSurfaceStyle,
    onPair: () -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = JaasTheme.colors
    val st = uiState.companionState
    val dotColor = when (st.status) {
        CompanionConnectionStatus.CONNECTED -> colors.success
        CompanionConnectionStatus.CONNECTING,
        CompanionConnectionStatus.DISCOVERING -> colors.accent
        CompanionConnectionStatus.UNAUTHORIZED -> colors.warning
        CompanionConnectionStatus.ERROR -> colors.error
        else -> colors.warning
    }
    val headline = when (st.status) {
        CompanionConnectionStatus.CONNECTED -> stringResource(R.string.p3_companion_connected)
        CompanionConnectionStatus.UNAUTHORIZED -> stringResource(R.string.p3_companion_unauthorized)
        else -> stringResource(R.string.p3_companion_not_connected)
    }

    AdaptiveSurfaceBox(
        surfaceStyle = surfaceStyle,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().testTag("companion_status_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(headline, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    val meta = buildString {
                        st.deviceName?.let { append(it) }
                        st.host?.let {
                            if (isNotEmpty()) append(" · ")
                            append(it)
                        }
                        if (st.lastRefreshedAtMs > 0L) {
                            if (isNotEmpty()) append(" · ")
                            append(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(st.lastRefreshedAtMs)))
                        }
                    }
                    if (meta.isNotEmpty()) {
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (st.status != CompanionConnectionStatus.CONNECTED && uiState.allApps.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.p3_offline_cache_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onPair,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("companion_pair_button"),
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (st.isPaired) "Companion" else stringResource(R.string.p3_pair_companion), maxLines = 1)
                }
                Button(
                    onClick = onRefresh,
                    enabled = st.isPaired && !uiState.isRefreshing,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("apps_refresh_button"),
                ) {
                    if (uiState.isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onAccent)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.p3_refresh), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun TvAppGridCard(
    app: TvAppItem,
    isLaunching: Boolean,
    surfaceStyle: RemoteSurfaceStyle,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
) {
    val colors = JaasTheme.colors
    AdaptiveSurfaceBox(
        surfaceStyle = surfaceStyle,
        shape = RoundedCornerShape(20.dp),
        accentHighlight = if (app.isFavorite) colors.accent else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = app.isInstalled && !isLaunching, onClick = onLaunch)
            .testTag("app_card_${app.packageName}"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                TvAppIconView(
                    appName = app.effectiveLabel,
                    localIconPath = app.localIconPath,
                    actionOrPackage = app.packageName,
                    size = 54.dp,
                    cornerRadius = 16.dp,
                    accentHex = app.accentColorHex,
                    modifier = Modifier.align(Alignment.Center),
                )
                if (isLaunching) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp).align(Alignment.Center),
                    )
                }
            }
            Text(
                text = app.effectiveLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (app.isInstalled) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (!app.isInstalled) {
                Text("Uninstalled", style = MaterialTheme.typography.labelSmall, color = colors.error)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (app.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (app.isFavorite) "Remove favourite" else "Add favourite",
                        tint = if (app.isFavorite) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onToggleHidden) {
                    Icon(
                        imageVector = if (app.isHidden) Icons.Rounded.RestoreFromTrash else Icons.Rounded.VisibilityOff,
                        contentDescription = if (app.isHidden) "Restore app" else "Hide app",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TvAppListRow(
    app: TvAppItem,
    isLaunching: Boolean,
    showOrderButtons: Boolean,
    surfaceStyle: RemoteSurfaceStyle,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val colors = JaasTheme.colors
    AdaptiveSurfaceBox(
        surfaceStyle = surfaceStyle,
        shape = RoundedCornerShape(18.dp),
        accentHighlight = if (app.isFavorite) colors.accent else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = app.isInstalled && !isLaunching, onClick = onLaunch),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvAppIconView(
                appName = app.effectiveLabel,
                localIconPath = app.localIconPath,
                actionOrPackage = app.packageName,
                size = 44.dp,
                cornerRadius = 12.dp,
                accentHex = app.accentColorHex,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.effectiveLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (app.isInstalled) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (app.isInstalled) app.category else "Uninstalled on TV",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (app.isInstalled) colors.textSecondary else colors.error,
                    maxLines = 1,
                )
            }
            if (isLaunching) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
            } else {
                if (showOrderButtons) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (app.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (app.isFavorite) "Remove favourite" else "Add favourite",
                        tint = if (app.isFavorite) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onToggleHidden) {
                    Icon(
                        imageVector = if (app.isHidden) Icons.Rounded.RestoreFromTrash else Icons.Rounded.VisibilityOff,
                        contentDescription = if (app.isHidden) "Restore app" else "Hide app",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualPackageDialog(
    onAdd: (packageName: String, label: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JaasTheme.colors
    var pkg by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Add Manual Shortcut", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Advanced personal-use shortcut. Package will only launch if installed on your TV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it.trim() },
                    label = { Text("Package name") },
                    placeholder = { Text("com.google.android.youtube.tv") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.buttonBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("manual_pkg_input"),
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Display label (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.buttonBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("manual_label_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(pkg, label) },
                enabled = pkg.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            ) {
                Text("Add Shortcut")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
