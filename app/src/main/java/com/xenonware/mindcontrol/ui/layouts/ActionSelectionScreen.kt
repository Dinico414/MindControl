package com.xenonware.mindcontrol.ui.layouts

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.xenon.mylibrary.ActivityScreen
import com.xenon.mylibrary.res.XenonDialog
import com.xenon.mylibrary.res.XenonTextField
import com.xenon.mylibrary.values.LargestSpacing
import com.xenonware.mindcontrol.KeyInput
import com.xenonware.mindcontrol.R
import com.xenonware.mindcontrol.SettingsManager
import com.xenonware.mindcontrol.ShellManager
import com.xenonware.mindcontrol.ui.res.ActionIcon
import com.xenonware.mindcontrol.ui.res.AodStylePickerDialog
import com.xenonware.mindcontrol.ui.res.LiftToWakeWarningDialog
import com.xenonware.mindcontrol.ui.res.disabledReasonFor
import com.xenonware.mindcontrol.ui.res.formatKeyInputDisplayName
import com.xenonware.mindcontrol.ui.res.getActionDisplayName
import com.xenonware.mindcontrol.ui.res.getTypeDisplayName
import com.xenonware.mindcontrol.ui.res.horizontalFadingEdges
import com.xenonware.mindcontrol.ui.res.isActionDisabled
import com.xenonware.mindcontrol.ui.res.topFadingEdge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

data class ActionConfig(val keyCode: Int, val state: String, val type: String)

val ActionConfigSaver = listSaver<ActionConfig?, Any>(
    save = { if (it == null) emptyList() else listOf(it.keyCode, it.state, it.type) },
    restore = { if (it.isEmpty()) null else ActionConfig(it[0] as Int, it[1] as String, it[2] as String) }
)

/** Actions that repeat while the button is held – shown with a "»" marker in the lists. */
private val CONTINUOUS_ACTIONS = setOf(
    SettingsManager.ACTION_VOLUME_UP,
    SettingsManager.ACTION_VOLUME_DOWN,
    SettingsManager.ACTION_SCROLL_UP_SMOOTH,
    SettingsManager.ACTION_SCROLL_DOWN_SMOOTH,
    SettingsManager.ACTION_SCROLL_UP_SMOOTH_FAST,
    SettingsManager.ACTION_SCROLL_DOWN_SMOOTH_FAST,
    "TAP_SCROLL_UP_SMOOTH",
    "TAP_SCROLL_DOWN_SMOOTH",
    SettingsManager.ACTION_BRIGHTNESS_UP,
    SettingsManager.ACTION_BRIGHTNESS_DOWN,
    SettingsManager.ACTION_KEY_INPUT,
) + SettingsManager.ARROW_ACTIONS

@Composable
fun ActionSelectionScreen(
    config: ActionConfig,
    onBack: () -> Unit,
    onActionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        stringResource(R.string.tab_actions),
        stringResource(R.string.tab_keyboard),
        stringResource(R.string.tab_apps),
        stringResource(R.string.tab_shortcuts),
        stringResource(R.string.tab_activities),
        stringResource(R.string.tab_system),
        stringResource(R.string.tab_media),
        stringResource(R.string.tab_display)
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val isScreenOff = config.state == "OFF"
    var shellReady by remember { mutableStateOf(false) }
    var rootReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            shellReady = ShellManager.isAvailable()
            rootReady = ShellManager.isRootAvailable()
            kotlinx.coroutines.delay(2000.milliseconds)
        }
    }

    val displayType = getTypeDisplayName(config.type)

    ActivityScreen(
        modifier = modifier,
        titleText = stringResource(R.string.select_action_title, displayType),
        onNavigationIconClick = onBack,
        navigationIcon = {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back)
            )
        },
        expandable = false,
        contentModifier = Modifier.fillMaxSize(),
        content = { paddingValues ->
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.height(16.dp))

                PrimaryScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    edgePadding = 32.dp,
                    indicator = {},
                    divider = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalFadingEdges(28.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val selected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                )
                                .then(
                                    if (!selected) Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(30.dp)
                                    ) else Modifier
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .topFadingEdge(16.dp)
                ) { page ->
                    val contentPadding = PaddingValues(
                        top = 16.dp,
                        bottom = 16.dp + paddingValues.calculateBottomPadding(),
                        start = 16.dp,
                        end = 16.dp
                    )
                    when (page) {
                        0 -> ActionsTab(config, onActionSelected, shellReady, contentPadding)
                        1 -> KeyboardTab(config, onActionSelected, shellReady, contentPadding)
                        2 -> AppsTab(config, onActionSelected, isScreenOff, contentPadding)
                        3 -> ShortcutsTab(config, onActionSelected, isScreenOff, contentPadding)
                        4 -> ActivitiesTab(config, onActionSelected, isScreenOff, rootReady, contentPadding)
                        5 -> SystemTab(config, onActionSelected, shellReady, contentPadding)
                        6 -> MediaTab(config, onActionSelected, shellReady, contentPadding)
                        7 -> DisplayTab(config, onActionSelected, shellReady, contentPadding)
                    }
                }
            }
        }
    )
}

@Composable
fun ActionsTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    shellReady: Boolean,
    contentPadding: PaddingValues
) {
    val actions = listOf(
        SettingsManager.ACTION_NONE,
        SettingsManager.ACTION_DEFAULT,
        SettingsManager.ACTION_HOME,
        SettingsManager.ACTION_BACK,
        SettingsManager.ACTION_RECENTS,
        SettingsManager.ACTION_SHOW_MENU,
        SettingsManager.ACTION_LOCK,
        SettingsManager.ACTION_AOD,
        SettingsManager.ACTION_FLASHLIGHT,
        SettingsManager.ACTION_SCREENSHOT,
        SettingsManager.ACTION_QUICK_SETTINGS,
        SettingsManager.ACTION_LAST_APP,
        SettingsManager.ACTION_APP_INFO,
        SettingsManager.ACTION_POWER_DIALOG,
        SettingsManager.ACTION_GOOGLE_SEARCH,
        SettingsManager.ACTION_ASSISTANT,
        SettingsManager.ACTION_SCROLL_UP,
        SettingsManager.ACTION_SCROLL_DOWN,
        SettingsManager.ACTION_SCROLL_UP_SMOOTH,
        SettingsManager.ACTION_SCROLL_DOWN_SMOOTH,
        SettingsManager.ACTION_SCROLL_UP_SMOOTH_FAST,
        SettingsManager.ACTION_SCROLL_DOWN_SMOOTH_FAST,
        SettingsManager.ACTION_COPY,
        SettingsManager.ACTION_CUT,
        SettingsManager.ACTION_PASTE,
        SettingsManager.ACTION_SPEED_DIAL,
        SettingsManager.ACTION_URL,
        SettingsManager.ACTION_QR_CODE,
    )
    ActionList(actions, config, onActionSelected, shellReady, contentPadding)
}

@Composable
fun KeyboardTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    shellReady: Boolean,
    contentPadding: PaddingValues
) {
    val actions = listOf(
        SettingsManager.ACTION_KEY_INPUT,
        SettingsManager.ACTION_ARROW_UP,
        SettingsManager.ACTION_ARROW_DOWN,
        SettingsManager.ACTION_ARROW_LEFT,
        SettingsManager.ACTION_ARROW_RIGHT,
        SettingsManager.ACTION_SHIFT_HOLD,
        SettingsManager.ACTION_SHIFT_LOCK,
        SettingsManager.ACTION_TAB,
        SettingsManager.ACTION_REVERSE_TAB,
        SettingsManager.ACTION_OPEN_EMOJI_KEYBOARD,
    )
    ActionList(actions, config, onActionSelected, shellReady, contentPadding)
}

@Composable
fun AppsTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    isScreenOff: Boolean,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val scope = rememberCoroutineScope()
    val apps = remember { mutableStateListOf<AppItem>() }

    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
            val appList = resolveInfos.map {
                AppItem(
                    it.loadLabel(pm).toString(),
                    it.activityInfo.packageName,
                    it.loadIcon(pm)
                )
            }.distinctBy { it.packageName }.sortedBy { it.name }
            withContext(Dispatchers.Main) {
                apps.clear()
                apps.addAll(appList)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (isScreenOff) {
            item {
                Text(
                    stringResource(R.string.wake_screen_apps_msg),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
        items(apps.size) { index ->
            val app = apps[index]
            val shape = when {
                apps.size == 1 -> RoundedCornerShape(30.dp)
                index == 0 -> RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                index == apps.size - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 30.dp, bottomEnd = 30.dp)
                else -> RoundedCornerShape(4.dp)
            }
            Surface(
                color = if (isScreenOff)
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = shape,
                modifier = Modifier.fillMaxWidth()
            ) {
                ListItem(
                    headlineContent = {
                        Text(
                            app.name,
                            color = if (isScreenOff)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    supportingContent = {
                        Text(
                            app.packageName,
                            color = if (isScreenOff)
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingContent = {
                        val bitmap = remember(app.packageName) { app.icon.toBitmap().asImageBitmap() }
                        Image(
                            bitmap,
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .then(if (isScreenOff) Modifier.alpha(0.38f) else Modifier)
                        )
                    },
                    modifier = Modifier
                        .clickable(enabled = !isScreenOff) {
                            SettingsManager.setAction(
                                context,
                                config.keyCode,
                                config.state,
                                config.type,
                                SettingsManager.PREFIX_APP + app.packageName
                            )
                            onActionSelected(app.name)
                        }
                        .padding(vertical = 4.dp),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
        }
    }
}

data class AppItem(val name: String, val packageName: String, val icon: Drawable)

data class ShortcutItem(val name: String, val packageName: String, val className: String, val icon: Drawable)

@Composable
fun ShortcutsTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    isScreenOff: Boolean,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val scope = rememberCoroutineScope()
    val shortcutItems = remember { mutableStateListOf<ShortcutItem>() }

    @Suppress("DEPRECATION")
    val shortcutLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@rememberLauncherForActivityResult

            Log.d("ShortcutsTab", "Shortcut picker returned data: ${data.extras?.keySet()}")

            val shortcutIntent =
                data.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT, Intent::class.java)

            val name = data.getStringExtra(Intent.EXTRA_SHORTCUT_NAME) ?: "Shortcut"
            val uri = shortcutIntent?.toUri(Intent.URI_INTENT_SCHEME)

            if (uri != null) {
                Log.d("ShortcutsTab", "Saving shortcut: $name -> $uri")
                SettingsManager.setAction(
                    context,
                    config.keyCode,
                    config.state,
                    config.type,
                    SettingsManager.PREFIX_SHORTCUT + uri + "||" + name
                )
                onActionSelected(name)
            } else {
                Log.e("ShortcutsTab", "Failed to extract shortcut intent from result")
            }
        }
    }

    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            val intent = Intent(Intent.ACTION_CREATE_SHORTCUT)
            val resolveInfos = pm.queryIntentActivities(intent, 0)
            val itemList = resolveInfos.map {
                ShortcutItem(
                    it.activityInfo.loadLabel(pm).toString().ifEmpty { it.loadLabel(pm).toString() },
                    it.activityInfo.packageName,
                    it.activityInfo.name,
                    it.loadIcon(pm)
                )
            }.sortedBy { it.name }
            withContext(Dispatchers.Main) {
                shortcutItems.clear()
                shortcutItems.addAll(itemList)
            }
        }
    }

    if (shortcutItems.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.no_shortcuts_found), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (isScreenOff) {
                item {
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            stringResource(R.string.wake_screen_shortcuts_msg),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        var overlayEnabled by remember {
                            mutableStateOf(SettingsManager.isScreenOffShortcutOverlayEnabled(context))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(R.string.screen_off_shortcut_overlay),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = overlayEnabled,
                                onCheckedChange = {
                                    overlayEnabled = it
                                    SettingsManager.setScreenOffShortcutOverlayEnabled(context, it)
                                }
                            )
                        }
                    }
                }
            }
            items(shortcutItems.size) { index ->
                val item = shortcutItems[index]
                val shape = when {
                    shortcutItems.size == 1 -> RoundedCornerShape(30.dp)
                    index == 0 -> RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                    index == shortcutItems.size - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 30.dp, bottomEnd = 30.dp)
                    else -> RoundedCornerShape(4.dp)
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = shape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ListItem(
                        headlineContent = {
                            Text(
                                item.name,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        },
                        supportingContent = {
                            Text(
                                item.packageName,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingContent = {
                            val bitmap = remember(item.packageName + item.className) { item.icon.toBitmap().asImageBitmap() }
                            Image(
                                bitmap,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp)
                            )
                        },
                        modifier = Modifier
                            .clickable {
                                val intent = Intent(Intent.ACTION_CREATE_SHORTCUT).apply {
                                    component = ComponentName(item.packageName, item.className)
                                    addCategory(Intent.CATEGORY_DEFAULT)
                                }
                                try {
                                    shortcutLauncher.launch(intent)
                                } catch (e: Exception) {
                                    Log.e("ShortcutsTab", "Failed to launch shortcut picker", e)
                                }
                            }
                            .padding(vertical = 4.dp),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }
    }
}

data class ActivityItem(
    val label: String,
    val packageName: String,
    val className: String,
    val appLabel: String,
    val icon: ImageBitmap?,
    val exported: Boolean
)

/** One app's activities, as shown under a collapsible header in the picker. */
data class ActivityPackageGroup(
    val packageName: String,
    val appLabel: String,
    val icon: ImageBitmap?,
    val activities: List<ActivityItem>
)

/**
 * Lists every `[activity]` of every installed app, the way dedicated activity launchers do.
 *
 * Applications expose far more entry points than the single launcher intent the Apps tab can see:
 * settings sub-screens, share targets, playback screens and internal tools all have their own
 * activity. Enumerating them needs package visibility (see `QUERY_ALL_PACKAGES` in the manifest),
 * which this app already relies on for its privileged tooling.
 *
 * The list is grouped by package: an app can own dozens of activities, and a flat list of
 * thousands of rows is impossible to scan. Groups start collapsed and open on a tap, or all at
 * once as soon as a search is entered.
 *
 * Non-exported activities are listed too, but flagged: the system blocks them for ordinary apps,
 * so they are only selectable while root is granted (the service then starts them through `am`).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActivitiesTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    isScreenOff: Boolean,
    rootReady: Boolean,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val scope = rememberCoroutineScope()
    val activityItems = remember { mutableStateListOf<ActivityItem>() }
    var loaded by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // The packages the user opened by hand. A search opens every group without touching this, so
    // clearing the query returns to exactly the groups the user had open before.
    var expandedByUser by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            // Out-of-band icons are decoded straight to a bitmap: there can be thousands of
            // activities, and decoding on the main thread per row would drop frames while
            // scrolling. Bitmaps are also cached per package, since most activities of one app
            // share its icon.
            val iconCache = mutableMapOf<String, ImageBitmap?>()
            fun cachedIcon(key: String, loader: () -> Drawable?): ImageBitmap? =
                iconCache.getOrPut(key) {
                    runCatching { loader()?.toBitmap()?.asImageBitmap() }.getOrNull()
                }

            val list = runCatching {
                pm.getInstalledPackages(
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                )
                    .flatMap { pkgInfo ->
                        // Packages without activities are common (services, providers) and are
                        // skipped before their icon is decoded.
                        val activities = pkgInfo.activities
                        if (activities.isNullOrEmpty()) return@flatMap emptyList()

                        val appLabel = runCatching {
                            pkgInfo.applicationInfo?.loadLabel(pm).toString()
                        }.getOrNull().orEmpty().ifEmpty { pkgInfo.packageName }
                        val appIconRes = pkgInfo.applicationInfo?.icon ?: 0
                        val appIcon = cachedIcon(pkgInfo.packageName) {
                            pkgInfo.applicationInfo?.loadIcon(pm)
                        }

                        activities.map { activityInfo ->
                            // The app icon is the common case. Only a per-activity icon that
                            // actually differs gets resolved separately.
                            val declaresOwnIcon =
                                activityInfo.icon != 0 && activityInfo.icon != appIconRes
                            val icon = if (declaresOwnIcon) {
                                cachedIcon("${pkgInfo.packageName}/${activityInfo.name}") {
                                    runCatching { activityInfo.loadIcon(pm) }.getOrNull()
                                } ?: appIcon
                            } else {
                                appIcon
                            }
                            ActivityItem(
                                label = runCatching { activityInfo.loadLabel(pm).toString() }
                                    .getOrNull().orEmpty().ifEmpty { activityInfo.name },
                                packageName = activityInfo.packageName,
                                className = activityInfo.name,
                                appLabel = appLabel,
                                icon = icon,
                                exported = activityInfo.exported
                            )
                        }
                    }
                    .sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
            }.getOrDefault(emptyList())

            withContext(Dispatchers.Main) {
                activityItems.clear()
                activityItems.addAll(list)
                loaded = true
            }
        }
    }

    val searching = query.isNotBlank()

    // Filtered once per query and per load, then folded into one group per package. The group
    // keeps the app's icon so the header can show it without decoding anything again.
    val groups = remember(activityItems.size, loaded, query) {
        val needle = query.trim().lowercase()
        activityItems
            .filter {
                needle.isEmpty() ||
                    it.label.lowercase().contains(needle) ||
                    it.className.lowercase().contains(needle) ||
                    it.packageName.lowercase().contains(needle) ||
                    it.appLabel.lowercase().contains(needle)
            }
            .groupBy { it.packageName }
            .map { (pkg, entries) ->
                ActivityPackageGroup(
                    packageName = pkg,
                    appLabel = entries.first().appLabel,
                    icon = entries.first().icon,
                    activities = entries.sortedBy { it.label.lowercase() }
                )
            }
            .sortedBy { it.appLabel.lowercase() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        XenonTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_activities_hint)) },
            // Same 16 dp gap below the tab selector as the other tabs get through their
            // list content padding.
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )

        if (!loaded) {
            // Out-of-band enumeration touches the package manager for every installed app and
            // decodes every icon, so there is always a visible beat before the list appears.
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ContainedLoadingIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.loading_activities),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            return@Column
        }

        if (groups.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.no_activities_found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            // Tiles inside one package stay tight; the gap between packages uses the same outer
            // group spacing the settings screens from Xenon-Commons use.
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (isScreenOff) {
                item {
                    Text(
                        stringResource(R.string.wake_screen_activities_msg),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            groups.forEachIndexed { groupIndex, group ->
                // A search opens every group so matches are never hidden behind a collapsed header.
                val expanded = searching || group.packageName in expandedByUser

                item(key = "group:${group.packageName}") {
                    ActivityGroupHeader(
                        group = group,
                        expanded = expanded,
                        // Every package group after the first is pushed down by the settings-style
                        // outer group spacing, so groups read as separate blocks.
                        topSpacing = if (groupIndex == 0) 0.dp else LargestSpacing,
                        // While searching the headers are informational: the groups are already
                        // open, so there is nothing to toggle.
                        onClick = if (searching) {
                            null
                        } else {
                            {
                                expandedByUser = if (group.packageName in expandedByUser) {
                                    expandedByUser - group.packageName
                                } else {
                                    expandedByUser + group.packageName
                                }
                            }
                        }
                    )
                }

                if (!expanded) return@forEachIndexed

                items(
                    count = group.activities.size,
                    key = { index -> "activity:${group.packageName}/${group.activities[index].className}" }
                ) { index ->
                    ActivityRow(
                        item = group.activities[index],
                        config = config,
                        isScreenOff = isScreenOff,
                        rootReady = rootReady,
                        onActionSelected = onActionSelected
                    )
                }
            }
        }
    }
}

/** Collapsible header for one package, showing its icon, name and activity count. */
@Composable
private fun ActivityGroupHeader(
    group: ActivityPackageGroup,
    expanded: Boolean,
    topSpacing: Dp,
    onClick: (() -> Unit)?
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topSpacing)
    ) {
        ListItem(
            headlineContent = {
                Text(
                    group.appLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            supportingContent = {
                Text(
                    text = group.packageName,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingContent = {
                val bitmap = group.icon
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp)
                    )
                } else {
                    ActionIcon(
                        action = SettingsManager.activityAction(
                            group.packageName,
                            group.activities.first().className,
                            group.appLabel
                        ),
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.activities.size.toString(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                    // No chevron while searching: the groups are forced open and cannot be
                    // collapsed, so an expand/collapse affordance would be a lie.
                    if (onClick != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (expanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            },
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = 4.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

/** One activity under an expanded package group. */
@Composable
private fun ActivityRow(
    item: ActivityItem,
    config: ActionConfig,
    isScreenOff: Boolean,
    rootReady: Boolean,
    onActionSelected: (String) -> Unit
) {
    val context = LocalContext.current
    val requiresRoot = !item.exported && !rootReady
    val disabled = isScreenOff || requiresRoot
    val action = SettingsManager.activityAction(item.packageName, item.className, item.label)

    Surface(
        color = if (disabled)
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        ListItem(
            headlineContent = {
                Text(
                    item.label,
                    color = if (disabled)
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            supportingContent = {
                Text(
                    text = if (requiresRoot) {
                        "${item.className} · ${stringResource(R.string.requires_root)}"
                    } else {
                        item.className
                    },
                    color = if (disabled)
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingContent = {
                val bitmap = item.icon
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .then(if (disabled) Modifier.alpha(0.38f) else Modifier)
                    )
                } else {
                    ActionIcon(
                        action = action,
                        modifier = Modifier.size(24.dp),
                        tint = if (disabled)
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                        else MaterialTheme.colorScheme.primary
                    )
                }
            },
            modifier = Modifier
                .clickable(enabled = !disabled) {
                    SettingsManager.setAction(
                        context,
                        config.keyCode,
                        config.state,
                        config.type,
                        action
                    )
                    onActionSelected(item.label)
                }
                .padding(vertical = 4.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
fun SystemTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    shellReady: Boolean,
    contentPadding: PaddingValues
) {
    val actions = listOf(
        SettingsManager.ACTION_VIBRATE_RINGER,
        SettingsManager.ACTION_CYCLE_SOUND_MODE,
        SettingsManager.ACTION_DND,
        SettingsManager.ACTION_NOTIFICATIONS,
        SettingsManager.ACTION_BRIGHTNESS_UP,
        SettingsManager.ACTION_BRIGHTNESS_DOWN,
        SettingsManager.ACTION_AUTO_BRIGHTNESS_TOGGLE,
        SettingsManager.ACTION_WIFI_TOGGLE,
        SettingsManager.ACTION_BLUETOOTH_TOGGLE,
        SettingsManager.ACTION_DATA_TOGGLE,
        SettingsManager.ACTION_NFC_TOGGLE,
        SettingsManager.ACTION_LOCATION_TOGGLE,
        SettingsManager.ACTION_ROTATE_TOGGLE,
        SettingsManager.ACTION_ROTATE_360,
        SettingsManager.ACTION_AUTOROTATE_TOGGLE
    )
    ActionList(actions, config, onActionSelected, shellReady, contentPadding)
}

@Composable
fun MediaTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    shellReady: Boolean,
    contentPadding: PaddingValues
) {
    val actions = listOf(
        SettingsManager.ACTION_VOLUME_UP,
        SettingsManager.ACTION_VOLUME_DOWN,
        SettingsManager.ACTION_MUTE_VOL,
        SettingsManager.ACTION_VOLUME_DIALOG,
        SettingsManager.ACTION_MUTE_MIC_TOGGLE,
        SettingsManager.ACTION_PLAY_PAUSE,
        SettingsManager.ACTION_STOP,
        SettingsManager.ACTION_PREVIOUS,
        SettingsManager.ACTION_NEXT,
        SettingsManager.ACTION_FAST_FORWARD,
        SettingsManager.ACTION_REWIND,
        SettingsManager.ACTION_STEP_FORWARD,
        SettingsManager.ACTION_STEP_BACKWARD,
    )
    ActionList(actions, config, onActionSelected, shellReady, contentPadding)
}

@Composable
fun DisplayTab(
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    shellReady: Boolean,
    contentPadding: PaddingValues
) {
    val sizeActions = listOf(
        SettingsManager.ACTION_ASPECT_RATIO_FULL_4_3,
        SettingsManager.ACTION_ASPECT_RATIO_FULL_16_9,
        SettingsManager.ACTION_ASPECT_RATIO_CYCLE,
        SettingsManager.ACTION_ASPECT_RATIO_UP,
        SettingsManager.ACTION_ASPECT_RATIO_DOWN,
        SettingsManager.ACTION_SIZE_FULL,
        SettingsManager.ACTION_SIZE_4_3,
        SettingsManager.ACTION_SIZE_16_9,
        SettingsManager.ACTION_CUSTOM_SIZE_TOGGLE,
    )
    val densityActions = listOf(
        SettingsManager.ACTION_DENSITY_300_400,
        SettingsManager.ACTION_DENSITY_300_200,
        SettingsManager.ACTION_DENSITY_CYCLE,
        SettingsManager.ACTION_DENSITY_UP,
        SettingsManager.ACTION_DENSITY_DOWN,
        SettingsManager.ACTION_DENSITY_200,
        SettingsManager.ACTION_DENSITY_300,
        SettingsManager.ACTION_DENSITY_400,
        SettingsManager.ACTION_CUSTOM_DENSITY_TOGGLE,
    )

    val context = LocalContext.current
    var showCustomSizeDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomDensityDialog by rememberSaveable { mutableStateOf(false) }

    var widthInput by rememberSaveable { mutableStateOf("") }
    var heightInput by rememberSaveable { mutableStateOf("") }
    var densityInput by rememberSaveable { mutableStateOf("") }

    fun calculateAspectRatio(w: Int, h: Int): String {
        fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
        val div = gcd(w, h)
        val sw = w / div
        val sh = h / div
        val standard = when {
            (sw == 16 && sh == 9) || (sw == 9 && sh == 16) -> if (sw > sh) "16:9" else "9:16"
            (sw == 4 && sh == 3) || (sw == 3 && sh == 4) -> if (sw > sh) "4:3" else "3:4"
            (sw == 1 && sh == 1) -> "1:1"
            (sw == 3 && sh == 2) || (sw == 2 && sh == 3) -> if (sw > sh) "3:2" else "2:3"
            (sw == 5 && sh == 4) || (sw == 4 && sh == 5) -> if (sw > sh) "5:4" else "4:5"
            (sw == 18 && sh == 9) || (sw == 9 && sh == 18) -> if (sw > sh) "18:9 (2:1)" else "9:18 (1:2)"
            (sw == 19 && sh == 9) || (sw == 9 && sh == 19) -> if (sw > sh) "19:9" else "9:19"
            (sw == 20 && sh == 9) || (sw == 9 && sh == 20) -> if (sw > sh) "20:9" else "9:20"
            (sw == 21 && sh == 9) || (sw == 9 && sh == 21) -> if (sw > sh) "21:9" else "9:21"
            else -> {
                val ratio = if (h > 0) w.toFloat() / h else 1f
                String.format(Locale.US, "%.2f:1 (%d:%d)", ratio, sw, sh)
            }
        }
        return standard
    }

    val customSizeBaseName = stringResource(R.string.action_custom_size_toggle)
    val customDensityBaseName = stringResource(R.string.action_custom_density_toggle)

    if (showCustomSizeDialog) {
        val wVal = widthInput.toIntOrNull()
        val hVal = heightInput.toIntOrNull()
        val isValid = wVal != null && hVal != null && wVal in 650..2000 && hVal in 650..2000
        val ratioText = if (wVal != null && hVal != null && wVal > 0 && hVal > 0) {
            calculateAspectRatio(wVal, hVal)
        } else null

        XenonDialog(
            properties = DialogProperties(usePlatformDefaultWidth = true),
            onDismissRequest = { showCustomSizeDialog = false },
            title = stringResource(R.string.custom_size_title),
            confirmButtonText = stringResource(R.string.ok),
            onConfirmButtonClick = {
                if (wVal != null && hVal != null && isValid) {
                    val sizeString = "${wVal}x${hVal}"
                    SettingsManager.setAction(
                        context,
                        config.keyCode,
                        config.state,
                        config.type,
                        SettingsManager.PREFIX_CUSTOM_SIZE + sizeString
                    )
                    onActionSelected("$customSizeBaseName: $sizeString")
                    showCustomSizeDialog = false
                }
            },
            content = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = widthInput,
                        onValueChange = { widthInput = it.filter { char -> char.isDigit() } },
                        singleLine = true,
                        label = { Text(stringResource(R.string.width_hint)) },
                        placeholder = { Text("Width") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = heightInput,
                        onValueChange = { heightInput = it.filter { char -> char.isDigit() } },
                        singleLine = true,
                        label = { Text(stringResource(R.string.height_hint)) },
                        placeholder = { Text("Height") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (ratioText != null) {
                        Text(
                            text = stringResource(R.string.aspect_ratio_label, ratioText),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!isValid && (widthInput.isNotEmpty() || heightInput.isNotEmpty())) {
                        Text(
                            text = stringResource(R.string.invalid_size_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )
    }

    if (showCustomDensityDialog) {
        val dVal = densityInput.toIntOrNull()
        val isValid = dVal != null && dVal in 150..600

        XenonDialog(
            properties = DialogProperties(usePlatformDefaultWidth = true),
            onDismissRequest = { showCustomDensityDialog = false },
            title = stringResource(R.string.custom_density_title),
            confirmButtonText = stringResource(R.string.ok),
            onConfirmButtonClick = {
                if (dVal != null && isValid) {
                    SettingsManager.setAction(
                        context,
                        config.keyCode,
                        config.state,
                        config.type,
                        SettingsManager.PREFIX_CUSTOM_DENSITY + dVal
                    )
                    onActionSelected("$customDensityBaseName: $dVal")
                    showCustomDensityDialog = false
                }
            },
            content = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = densityInput,
                        onValueChange = { densityInput = it.filter { char -> char.isDigit() } },
                        singleLine = true,
                        label = { Text(stringResource(R.string.density_hint)) },
                        placeholder = { Text("Density") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isValid && densityInput.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.invalid_density_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(sizeActions.size) { index ->
            val action = sizeActions[index]
            val disabled = isActionDisabled(action, shellReady)
            val disabledReasonRes = disabledReasonFor(action, shellReady)
            val displayName = getActionDisplayName(action)
            val shape = when (index) {
                0 -> RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                sizeActions.size - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 30.dp, bottomEnd = 30.dp)
                else -> RoundedCornerShape(4.dp)
            }
            Surface(
                color = if (disabled)
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = shape,
                modifier = Modifier.fillMaxWidth()
            ) {
                ListItem(
                    headlineContent = {
                        Text(
                            displayName,
                            color = if (disabled)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    supportingContent = disabledReasonRes?.let { resId ->
                        {
                            Text(
                                stringResource(resId),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    leadingContent = {
                        ActionIcon(
                            action = action,
                            modifier = Modifier.size(24.dp),
                            tint = if (disabled)
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .clickable(enabled = !disabled) {
                            if (action == SettingsManager.ACTION_CUSTOM_SIZE_TOGGLE) {
                                val currentSavedAction =
                                    SettingsManager.getAction(context, config.keyCode, config.state, config.type)
                                if (currentSavedAction.startsWith(SettingsManager.PREFIX_CUSTOM_SIZE)) {
                                    val parts = currentSavedAction.removePrefix(SettingsManager.PREFIX_CUSTOM_SIZE).split("x")
                                    widthInput = parts.getOrNull(0) ?: ""
                                    heightInput = parts.getOrNull(1) ?: ""
                                } else {
                                    widthInput = ""
                                    heightInput = ""
                                }
                                showCustomSizeDialog = true
                            } else {
                                SettingsManager.setAction(context, config.keyCode, config.state, config.type, action)
                                onActionSelected(displayName)
                            }
                        }
                        .padding(vertical = 4.dp),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }

        items(densityActions.size) { index ->
            val action = densityActions[index]
            val disabled = isActionDisabled(action, shellReady)
            val disabledReasonRes = disabledReasonFor(action, shellReady)
            val displayName = getActionDisplayName(action)
            val shape = when (index) {
                0 -> RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                densityActions.size - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 30.dp, bottomEnd = 30.dp)
                else -> RoundedCornerShape(4.dp)
            }
            Surface(
                color = if (disabled)
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = shape,
                modifier = Modifier.fillMaxWidth()
            ) {
                ListItem(
                    headlineContent = {
                        Text(
                            displayName,
                            color = if (disabled)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    supportingContent = disabledReasonRes?.let { resId ->
                        {
                            Text(
                                stringResource(resId),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    leadingContent = {
                        ActionIcon(
                            action = action,
                            modifier = Modifier.size(24.dp),
                            tint = if (disabled)
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .clickable(enabled = !disabled) {
                            if (action == SettingsManager.ACTION_CUSTOM_DENSITY_TOGGLE) {
                                val currentSavedAction =
                                    SettingsManager.getAction(context, config.keyCode, config.state, config.type)
                                densityInput = if (currentSavedAction.startsWith(SettingsManager.PREFIX_CUSTOM_DENSITY)) {
                                    currentSavedAction.removePrefix(SettingsManager.PREFIX_CUSTOM_DENSITY)
                                } else {
                                    ""
                                }
                                showCustomDensityDialog = true
                            } else {
                                SettingsManager.setAction(context, config.keyCode, config.state, config.type, action)
                                onActionSelected(displayName)
                            }
                        }
                        .padding(vertical = 4.dp),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
        }
    }
}

@Composable
fun ActionList(
    actions: List<String>,
    config: ActionConfig,
    onActionSelected: (String) -> Unit,
    shellReady: Boolean = true,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    var showInputDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showAodStyleDialog by rememberSaveable { mutableStateOf(false) }
    var showLiftToWakeWarning by rememberSaveable { mutableStateOf(false) }
    var inputValue by rememberSaveable { mutableStateOf("") }

    val aodActionName = stringResource(R.string.action_aod)
    val styleText = stringResource(R.string.style_text)
    val styleConcentric = stringResource(R.string.style_concentric)
    val styleStacked = stringResource(R.string.style_stacked)
    val styleInline = stringResource(R.string.style_inline)
    val styleAnalog = stringResource(R.string.style_analog)
    val styleStackedDot = stringResource(R.string.style_stacked_dot)
    val styleStackedDigital = stringResource(R.string.style_stacked_digital)
    val styleInlineDot = stringResource(R.string.style_inline_dot)
    val styleInlineDigital = stringResource(R.string.style_inline_digital)
    val stylePlanets = stringResource(R.string.style_planets)
    val styleSpinner = stringResource(R.string.style_spinner)
    val stylePixelStacked = stringResource(R.string.style_pixel_stacked)
    val stylePixelInline = stringResource(R.string.style_pixel_inline)
    val styleBlocks = stringResource(R.string.style_blocks)
    val styleBars = stringResource(R.string.style_bars)
    val styleTrack = stringResource(R.string.style_track)
    val styleDigitalAbstract = stringResource(R.string.style_digital_abstract)
    val styleCubes = stringResource(R.string.style_cubes)
    val speedDialName = stringResource(R.string.speed_dial)
    val urlName = stringResource(R.string.url)
    val qrCodeName = stringResource(R.string.qr_code)

    var showKeyInputDialog by rememberSaveable { mutableStateOf(false) }
    var letterInput by rememberSaveable { mutableStateOf("") }
    var shiftChecked by rememberSaveable { mutableStateOf(false) }
    var ctrlChecked by rememberSaveable { mutableStateOf(false) }
    var altChecked by rememberSaveable { mutableStateOf(false) }

    if (showKeyInputDialog) {
        val keyName = KeyInput.normalizeName(letterInput)
        val isValid = KeyInput.isValid(keyName)

        // Label shown on the chip -> key name stored in the action
        val specialKeys = listOf(
            stringResource(R.string.arrow_up) to "Up",
            stringResource(R.string.arrow_down) to "Down",
            stringResource(R.string.arrow_left) to "Left",
            stringResource(R.string.arrow_right) to "Right",
            "Tab" to "Tab",
            "Enter" to "Enter",
            "Space" to "Space",
            "Backspace" to "Backspace",
            "Delete" to "Delete",
            "Esc" to "Esc",
            "Home" to "Home",
            "End" to "End",
            "Page Up" to "PgUp",
            "Page Down" to "PgDn",
        )

        XenonDialog(
            onDismissRequest = { showKeyInputDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = true),
            title = stringResource(R.string.key_input_title),
            confirmButtonText = stringResource(R.string.ok),
            onConfirmButtonClick = {
                if (isValid) {
                    val spec = KeyInput.Spec(shiftChecked, ctrlChecked, altChecked, keyName)
                    SettingsManager.setAction(
                        context,
                        config.keyCode,
                        config.state,
                        config.type,
                        KeyInput.encode(spec)
                    )
                    onActionSelected(formatKeyInputDisplayName(shiftChecked, ctrlChecked, altChecked, keyName))
                    showKeyInputDialog = false
                }
            },
            content = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = letterInput,
                        onValueChange = { input -> letterInput = input },
                        singleLine = true,
                        isError = letterInput.isNotEmpty() && !isValid,
                        label = { Text(stringResource(R.string.enter_letter_hint)) },
                        placeholder = { Text("e.g. A, 1, /, F5, Space") },
                        supportingText = if (letterInput.isNotEmpty() && !isValid) {
                            { Text(stringResource(R.string.key_input_invalid)) }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        specialKeys.forEach { (label, keyVal) ->
                            FilterChip(
                                selected = keyName.equals(keyVal, ignoreCase = true),
                                onClick = { letterInput = keyVal },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { shiftChecked = !shiftChecked }
                        ) {
                            Checkbox(
                                checked = shiftChecked,
                                onCheckedChange = { shiftChecked = it }
                            )
                            Text(stringResource(R.string.modifier_shift))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { ctrlChecked = !ctrlChecked }
                        ) {
                            Checkbox(
                                checked = ctrlChecked,
                                onCheckedChange = { ctrlChecked = it }
                            )
                            Text(stringResource(R.string.modifier_ctrl))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { altChecked = !altChecked }
                        ) {
                            Checkbox(
                                checked = altChecked,
                                onCheckedChange = { altChecked = it }
                            )
                            Text(stringResource(R.string.modifier_alt))
                        }
                    }

                    if (isValid) {
                        Text(
                            text = formatKeyInputDisplayName(shiftChecked, ctrlChecked, altChecked, keyName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        )
    }

    if (showLiftToWakeWarning) {
        LiftToWakeWarningDialog(
            onDismissRequest = { showLiftToWakeWarning = false },
            onIgnore = { dontShowAgain ->
                if (dontShowAgain) SettingsManager.setShowLiftToWakeWarning(context, false)
                showLiftToWakeWarning = false
                showAodStyleDialog = true
            },
            onDisable = { dontShowAgain ->
                if (dontShowAgain) SettingsManager.setShowLiftToWakeWarning(context, false)
                showLiftToWakeWarning = false
                showAodStyleDialog = true
            }
        )
    }

    if (showAodStyleDialog) {
        AodStylePickerDialog(
            onDismissRequest = { showAodStyleDialog = false },
            onStyleSelected = { style, mediaEnabled ->
                SettingsManager.setAodStyle(context, style)
                SettingsManager.setAodMediaEnabled(context, mediaEnabled)
                SettingsManager.setAction(context, config.keyCode, config.state, config.type, SettingsManager.ACTION_AOD)
                val styleName = when (style) {
                    SettingsManager.AodStyle.TEXT -> styleText
                    SettingsManager.AodStyle.CONCENTRIC -> styleConcentric
                    SettingsManager.AodStyle.STACKED -> styleStacked
                    SettingsManager.AodStyle.INLINE -> styleInline
                    SettingsManager.AodStyle.ANALOG -> styleAnalog
                    SettingsManager.AodStyle.STACKED_DOT -> styleStackedDot
                    SettingsManager.AodStyle.STACKED_DIGITAL -> styleStackedDigital
                    SettingsManager.AodStyle.INLINE_DOT -> styleInlineDot
                    SettingsManager.AodStyle.INLINE_DIGITAL -> styleInlineDigital
                    SettingsManager.AodStyle.PLANETS -> stylePlanets
                    SettingsManager.AodStyle.SPINNER -> styleSpinner
                    SettingsManager.AodStyle.PIXEL_STACKED -> stylePixelStacked
                    SettingsManager.AodStyle.PIXEL_INLINE -> stylePixelInline
                    SettingsManager.AodStyle.BLOCKS -> styleBlocks
                    SettingsManager.AodStyle.BARS -> styleBars
                    SettingsManager.AodStyle.TRACK -> styleTrack
                    SettingsManager.AodStyle.DIGITAL_ABSTRACT -> styleDigitalAbstract
                    SettingsManager.AodStyle.CUBED -> styleCubes
                }
                onActionSelected("$aodActionName: $styleName")
                showAodStyleDialog = false
            }
        )
    }

    if (showInputDialog != null) {
        val title = when (showInputDialog) {
            SettingsManager.ACTION_SPEED_DIAL -> stringResource(R.string.enter_number)
            SettingsManager.ACTION_URL -> stringResource(R.string.enter_url)
            SettingsManager.ACTION_QR_CODE -> stringResource(R.string.enter_qr_content)
            else -> ""
        }
        val label = when (showInputDialog) {
            SettingsManager.ACTION_SPEED_DIAL -> stringResource(R.string.phone_number_hint)
            SettingsManager.ACTION_URL -> stringResource(R.string.link_hint)
            SettingsManager.ACTION_QR_CODE -> stringResource(R.string.text_hint)
            else -> ""
        }
        XenonDialog(
            onDismissRequest = { showInputDialog = null },
            properties = DialogProperties(usePlatformDefaultWidth = true),
            title = title,
            confirmButtonText = stringResource(R.string.ok),
            onConfirmButtonClick = {
                val prefix = when (showInputDialog) {
                    SettingsManager.ACTION_SPEED_DIAL -> SettingsManager.PREFIX_SPEED_DIAL
                    SettingsManager.ACTION_URL -> SettingsManager.PREFIX_URL
                    SettingsManager.ACTION_QR_CODE -> SettingsManager.PREFIX_QR_CODE
                    else -> ""
                }
                SettingsManager.setAction(context, config.keyCode, config.state, config.type, prefix + inputValue)
                onActionSelected(
                    when (showInputDialog) {
                        SettingsManager.ACTION_SPEED_DIAL -> speedDialName
                        SettingsManager.ACTION_URL -> urlName
                        SettingsManager.ACTION_QR_CODE -> qrCodeName
                        else -> ""
                    }
                )
                showInputDialog = null
            },
            content = {
                OutlinedTextField(
                    value = inputValue,
                    onValueChange = { inputValue = it },
                    singleLine = true,
                    label = { Text(label) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(actions.size) { index ->
            val action = actions[index]
            val disabled = isActionDisabled(action, shellReady)
            val disabledReasonRes = disabledReasonFor(action, shellReady)

            val displayName = getActionDisplayName(action)
            val isContinuum = action in CONTINUOUS_ACTIONS

            val shape = when {
                actions.size == 1 -> RoundedCornerShape(30.dp)
                index == 0 -> RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                index == actions.size - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 30.dp, bottomEnd = 30.dp)
                else -> RoundedCornerShape(4.dp)
            }

            Surface(
                color = if (disabled)
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = shape,
                modifier = Modifier.fillMaxWidth()
            ) {
                ListItem(
                    headlineContent = {
                        Text(
                            displayName,
                            color = if (disabled)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    supportingContent = disabledReasonRes?.let { resId ->
                        {
                            Text(
                                stringResource(resId),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    leadingContent = {
                        ActionIcon(
                            action = action,
                            modifier = Modifier.size(24.dp),
                            tint = if (disabled)
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                            else MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingContent = if (isContinuum) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardDoubleArrowRight,
                                contentDescription = null,
                                tint = if (disabled)
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else null,
                    modifier = Modifier
                        .clickable(enabled = !disabled) {
                            if (action == SettingsManager.ACTION_KEY_INPUT) {
                                val saved = KeyInput.decode(
                                    SettingsManager.getAction(context, config.keyCode, config.state, config.type)
                                )
                                letterInput = saved?.key ?: ""
                                shiftChecked = saved?.shift ?: false
                                ctrlChecked = saved?.ctrl ?: false
                                altChecked = saved?.alt ?: false
                                showKeyInputDialog = true
                            } else if (action == SettingsManager.ACTION_AOD) {
                                if (SettingsManager.shouldShowLiftToWakeWarning(context)) {
                                    showLiftToWakeWarning = true
                                } else {
                                    showAodStyleDialog = true
                                }
                            } else if (action == SettingsManager.ACTION_SPEED_DIAL ||
                                action == SettingsManager.ACTION_URL ||
                                action == SettingsManager.ACTION_QR_CODE
                            ) {
                                showInputDialog = action
                                val currentSavedAction =
                                    SettingsManager.getAction(context, config.keyCode, config.state, config.type)
                                val prefix = when (action) {
                                    SettingsManager.ACTION_SPEED_DIAL -> SettingsManager.PREFIX_SPEED_DIAL
                                    SettingsManager.ACTION_URL -> SettingsManager.PREFIX_URL
                                    SettingsManager.ACTION_QR_CODE -> SettingsManager.PREFIX_QR_CODE
                                    else -> ""
                                }
                                inputValue =
                                    if (currentSavedAction.startsWith(prefix)) currentSavedAction.removePrefix(prefix) else ""
                            } else {
                                SettingsManager.setAction(context, config.keyCode, config.state, config.type, action)
                                onActionSelected(displayName)
                            }
                        }
                        .padding(vertical = 4.dp),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
        }
    }
}