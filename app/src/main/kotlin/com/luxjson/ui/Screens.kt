package com.luxjson.ui

import android.content.ClipData
import androidx.activity.compose.BackHandler
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.luxjson.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.luxjson.data.AppSettings
import com.luxjson.data.GithubUsernamePolicy
import com.luxjson.data.AppUiState
import com.luxjson.data.BlogPost
import com.luxjson.data.CommunityPost
import com.luxjson.data.NativeDebugLog
import com.luxjson.data.UpdateInstaller
import com.luxjson.data.UpdateInstallResult
import com.luxjson.data.Project
import com.luxjson.ui.theme.AccentColors
import com.luxjson.ui.theme.luxColors
import com.luxjson.viewmodel.AppViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private fun tr(settings: AppSettings, key: String) = Texts.get(settings.language, key)

private val LocalOpenAppInfoDrawer = staticCompositionLocalOf<() -> Unit> { {} }

private fun appLocale(language: String): Locale = when (language) {
    "pt" -> Locale.forLanguageTag("pt-BR")
    "es" -> Locale.forLanguageTag("es-ES")
    "fr" -> Locale.FRENCH
    "de" -> Locale.GERMAN
    "it" -> Locale.ITALIAN
    else -> Locale.US
}

private fun parsedInstant(value: String): Instant? =
    runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { java.time.OffsetDateTime.parse(value).toInstant() }.getOrNull()

private fun localizedDate(value: String, language: String): String {
    val instant = parsedInstant(value) ?: return value.take(10).ifBlank { "—" }
    return instant.atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(appLocale(language)))
}

private fun relativeCommunityDate(value: String, language: String): String {
    val instant = parsedInstant(value) ?: return value.take(10).ifBlank { "—" }
    val zone = ZoneId.systemDefault()
    val dateTime = instant.atZone(zone)
    val today = LocalDate.now(zone)
    return when (dateTime.toLocalDate()) {
        today -> Texts.get(language, "todayAt") + " " + dateTime.format(DateTimeFormatter.ofPattern("HH:mm", appLocale(language)))
        today.minusDays(1) -> Texts.get(language, "yesterday")
        else -> dateTime.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(appLocale(language)))
    }
}

private fun resolvedApiImage(value: String): String? {
    val clean = value.trim()
    if (clean.isBlank()) return null
    if (clean.startsWith("https://")) return clean
    if (clean.startsWith("/") && !clean.startsWith("//")) {
        return com.luxjson.BuildConfig.API_BASE_URL.removeSuffix("/api") + clean
    }
    return null
}

@Composable
private fun ScreenHeader(
    title: String,
    settings: AppSettings,
    vm: AppViewModel,
    showActions: Boolean = true,
    modifier: Modifier = Modifier
) {
    val openAppInfoDrawer = LocalOpenAppInfoDrawer.current
    var contactVisible by rememberSaveable { mutableStateOf(false) }
    AppHeader(
        title = title,
        contactLabel = tr(settings, "contact"),
        infoLabel = tr(settings, "info"),
        onContact = { contactVisible = true },
        onInfo = { openAppInfoDrawer() },
        showActions = showActions,
        modifier = modifier.fillMaxWidth()
    )
    if (contactVisible) ContactDialog(vm = vm, settings = settings, onClose = { contactVisible = false })
}

@Composable
private fun LoadingState(label: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 52.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        LText(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickStat(icon: Int, value: String, label: String, modifier: Modifier = Modifier) {
    LCard(modifier = modifier, radius = 20.dp, padding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MaterialSymbol(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
            LText(label, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
        }
        LText(value, size = 27)
    }
}

@Composable
private fun AppInfoDrawerSheet(
    settings: AppSettings,
    onClose: () -> Unit,
    onRepository: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.widthIn(min = 280.dp, max = 360.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol(
                            R.drawable.ic_ms_info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LText(tr(settings, "appName"), size = 23, weight = FontWeight.Bold)
                    SmallTag("v${com.luxjson.BuildConfig.VERSION_NAME} · Android", MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onClose) {
                    MaterialSymbol(
                        R.drawable.ic_ms_close,
                        contentDescription = tr(settings, "close"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LText(
                tr(settings, "infoText"),
                size = 14,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LPrimaryButton(
                text = tr(settings, "repository"),
                onClick = onRepository,
                trailing = true
            )
            LSecondaryButton(
                text = tr(settings, "close"),
                onClick = onClose
            )
        }
    }
}


@Composable
fun AppInfoDrawerHost(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openExternal = rememberOpenExternal()

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = false,
            drawerContent = {
                AppInfoDrawerSheet(
                    settings = settings,
                    onClose = { scope.launch { drawerState.close() } },
                    onRepository = {
                        openExternal("https://github.com/luxjson/luxjson-app")
                        scope.launch { drawerState.close() }
                    }
                )
            },
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.38f)
        ) {
            CompositionLocalProvider(
                LocalOpenAppInfoDrawer provides { scope.launch { drawerState.open() } },
                content = content
            )
        }

        // `key()` forces this BackHandler's underlying OnBackPressedCallback to be disposed
        // and re-registered every time the drawer opens, instead of just flipping `enabled`
        // on a callback registered once at first composition. Without this, NavHost's own
        // predictive-back callback (nested inside `content`, above) re-registers itself on
        // every navController.navigate() call and ends up ahead of this one in the
        // dispatcher's priority stack - so after switching tabs once, system Back would stop
        // closing this drawer and get swallowed by NavHost instead (reproduced by
        // NavigationSmokeTest.appInfoOpensMaterialDrawerAndClosesWithSystemBack, which used to
        // time out on its second open/close cycle). Re-registering on open always puts this
        // handler back in front, regardless of how many times NavHost has navigated meanwhile.
        key(drawerState.targetValue == DrawerValue.Open) {
            BackHandler(
                enabled = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
            ) {
                scope.launch { drawerState.close() }
            }
        }
    }
}

@Composable
fun HomeScreen(
    vm: AppViewModel,
    settings: AppSettings,
    state: AppUiState,
    nav: NavController
) {
    val openExternal = rememberOpenExternal()
    var contact by rememberSaveable { mutableStateOf(false) }
    var selectedProject by remember { mutableStateOf<Project?>(null) }
    val openAppInfoDrawer = LocalOpenAppInfoDrawer.current
    PullToRefreshBox(
        isRefreshing = state.loadingHome,
        onRefresh = { vm.loadHome() },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 125.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            AppHeader(
                title = tr(settings, "appName"),
                contactLabel = tr(settings, "contact"),
                infoLabel = tr(settings, "info"),
                onContact = { contact = true },
                onInfo = { openAppInfoDrawer() },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 350.dp),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    LText(tr(settings, "hero"), size = 42, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(12.dp))
                    LText(tr(settings, "desc"), size = 15, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp)).clickable(role = Role.Button) { nav.navigate("projects") },
                        shape = RoundedCornerShape(27.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LText(tr(settings, "projects"), color = MaterialTheme.colorScheme.onPrimary, weight = FontWeight.Bold)
                            MaterialSymbol(R.drawable.ic_ms_arrow_forward, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
        item {
            SectionTitle(tr(settings, "quickAccess"))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickLink(R.drawable.ic_ms_code, tr(settings, "projects"), tr(settings, "projectsDesc"), { nav.navigate("projects") }, Modifier.weight(1f))
                QuickLink(R.drawable.ic_ms_groups, tr(settings, "community"), tr(settings, "communityDesc"), { nav.navigate("community") }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickLink(R.drawable.ic_ms_article, tr(settings, "blog"), tr(settings, "blogDesc"), { nav.navigate("blog") }, Modifier.weight(1f))
                QuickLink(R.drawable.ic_ms_tune, tr(settings, "settings"), tr(settings, "settingsDesc"), { nav.navigate("settings") }, Modifier.weight(1f))
            }
        }
        item {
            SectionTitle(tr(settings, "recentProjects"))
            when {
                state.loadingHome && state.projects.isEmpty() -> repeat(3) { ProjectSkeleton() }
                state.projects.isEmpty() -> EmptyState(R.drawable.ic_ms_code, state.lastError ?: tr(settings, "noProjects"))
                else -> {
                    state.projects.take(3).forEach { project ->
                        ProjectTile(project) { selectedProject = project }
                    }
                    LSecondaryButton(tr(settings, "viewAll")) { nav.navigate("projects") }
                }
            }
        }
        item {
            LCard(radius = 30.dp, padding = 21.dp) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    LText(tr(settings, "builtWithPurpose"), size = 27, modifier = Modifier.weight(1f))
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            MaterialSymbol(R.drawable.ic_ms_auto_awesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
                        }
                    }
                }
                LText(tr(settings, "overviewDesc"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13)
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    QuickStat(R.drawable.ic_ms_code, state.profile?.publicRepos?.toString() ?: "—", tr(settings, "projectsStat"), Modifier.weight(1f))
                    QuickStat(R.drawable.ic_ms_groups, state.profile?.followers?.toString() ?: "—", tr(settings, "followers"), Modifier.weight(1f))
                }
            }
        }
        item { SectionTitle(tr(settings, "ideasIntoReality")) }
        item {
            Column {
                BuildItem("01", tr(settings, "software"), tr(settings, "softwareDesc"), R.drawable.ic_ms_terminal)
                BuildItem("02", tr(settings, "communityBuild"), tr(settings, "communityBuildDesc"), R.drawable.ic_ms_groups)
                BuildItem("03", tr(settings, "web"), tr(settings, "webDesc"), R.drawable.ic_ms_language)
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 230.dp).clip(RoundedCornerShape(30.dp)).clickable(role = Role.Button) { nav.navigate("projects") },
                color = MaterialTheme.colorScheme.onSurface
            ) {
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialSymbol(R.drawable.ic_ms_rocket_launch, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                        MaterialSymbol(R.drawable.ic_ms_arrow_outward, contentDescription = null, tint = MaterialTheme.colorScheme.surface)
                    }
                    LText(tr(settings, "seeWhatBuilding"), size = 31, color = MaterialTheme.colorScheme.surface)
                    LText(tr(settings, "featuredDesc"), size = 13, color = MaterialTheme.colorScheme.surfaceVariant)
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                }
            }
        }
        item { SocialFooter(settings) { openAppInfoDrawer() } }
    }
    selectedProject?.let { project ->
        ProjectDialog(project, settings) { selectedProject = null }
    }
    if (contact) ContactDialog(vm = vm, settings = settings, onClose = { contact = false })
    }
}

@Composable
private fun BuildItem(
    number: String,
    title: String,
    description: String,
    icon: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(45.dp)) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            LText(title, size = 16)
            LText(description, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
        }
        LText(number, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
}

@Composable
private fun SocialIconButton(
    icon: Int,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onSurface
        ) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol(
                    icon,
                    contentDescription = description,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun SocialBrandIconButton(
    iconRes: Int,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(46.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onSurface
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = description,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SocialFooter(settings: AppSettings, onInfo: () -> Unit) {
    val openExternal = rememberOpenExternal()
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LText(tr(settings, "appName"), size = 31)
        LText(tr(settings, "homeShort"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            SocialBrandIconButton(R.drawable.ic_brand_github, "GitHub") { openExternal("https://github.com/luxjson") }
            SocialBrandIconButton(R.drawable.ic_brand_instagram, "Instagram") { openExternal("https://instagram.com/luxjson") }
            SocialBrandIconButton(R.drawable.ic_brand_linkedin, "LinkedIn") { openExternal("https://www.linkedin.com/company/luxjson") }
            SocialIconButton(R.drawable.ic_ms_info, tr(settings, "info"), onInfo)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortfolioSectionHeader(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.displayMedium)
        Text(
            description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ProjectsScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var selected by remember { mutableStateOf<Project?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val openAppInfoDrawer = LocalOpenAppInfoDrawer.current
    val visibleProjects = remember(state.projects, query) {
        val term = query.trim()
        if (term.isEmpty()) state.projects else state.projects.filter { project ->
            listOf(project.name, project.description, project.language)
                .plus(project.topics)
                .any { it.contains(term, ignoreCase = true) }
        }
    }
    LaunchedEffect(Unit) { if (state.projects.isEmpty() && !state.loadingProjects) vm.refreshProjects() }

    PullToRefreshBox(
        isRefreshing = state.loadingProjects,
        onRefresh = { vm.refreshProjects() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { ScreenHeader(tr(settings, "projects"), settings, vm) }
            item {
                NativeTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = tr(settings, "searchProjects"),
                    leading = R.drawable.ic_ms_search,
                    modifier = Modifier.testTag("projects-search")
                )
            }
            if (state.loadingProjects && state.projects.isEmpty()) item { repeat(3) { ProjectSkeleton(settings.animations) } }
            if (!state.loadingProjects && visibleProjects.isEmpty()) {
                val emptyMessage = if (state.projects.isEmpty()) state.lastError ?: tr(settings, "noProjects") else tr(settings, "noResults")
                item { EmptyState(R.drawable.ic_ms_code, emptyMessage) }
                if (state.projects.isEmpty()) item { LPrimaryButton(tr(settings, "retry"), { vm.refreshProjects() }) }
            }
            items(visibleProjects, key = { it.id }) { project ->
                ProjectTile(project = project, onClick = { selected = project })
            }
            item { SocialFooter(settings) { openAppInfoDrawer() } }
        }
    }

    selected?.let { project -> ProjectDialog(project, settings, onClose = { selected = null }) }
}

@Composable
fun ProjectTile(project: Project, onClick: () -> Unit) {
    LCard(modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick), radius = 28.dp, padding = 0.dp, contentSpacing = 0.dp) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(132.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (project.avatarUrl.isNotBlank()) {
                    AsyncImage(model = project.avatarUrl, contentDescription = null, modifier = Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
                } else {
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), modifier = Modifier.size(58.dp)) {
                        Box(contentAlignment = Alignment.Center) { MaterialSymbol(R.drawable.ic_ms_code, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    LText(project.language.ifBlank { "CODE" }.uppercase(), color = MaterialTheme.colorScheme.primary, size = 10, weight = FontWeight.Bold)
                    LText(project.name.split("-").joinToString("-") { it.replaceFirstChar { first -> first.uppercase() } }, size = 22, maxLines = 1)
                }
                MaterialSymbol(R.drawable.ic_ms_open_in_new, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Column(modifier = Modifier.height(128.dp).padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LText(project.description.ifBlank { "—" }, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 14, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LText("★ ${project.stars}", size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LText("⑂ ${project.forks}", size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LText("● ${project.openIssues}", size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectDialog(project: Project, settings: AppSettings, onClose: () -> Unit) {
    val openExternal = rememberOpenExternal()
    val demoUri = remember(project.homepage) {
        runCatching { Uri.parse(project.homepage.trim()) }.getOrNull()
            ?.takeIf { it.scheme == "https" && !it.host.isNullOrBlank() && it.userInfo == null }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    LText(tr(settings, "project").uppercase(appLocale(settings.language)), color = MaterialTheme.colorScheme.primary, size = 11, weight = FontWeight.Bold)
                    LText(project.name.replace("-", " ").split(" ").joinToString(" ") { word -> word.replaceFirstChar { first -> first.uppercase(appLocale(settings.language)) } }, size = 30, maxLines = 2)
                }
                androidx.compose.material3.IconButton(onClick = onClose) {
                    MaterialSymbol(R.drawable.ic_ms_close, contentDescription = tr(settings, "close"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(25.dp))
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LCard(modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp), radius = 22.dp, padding = 20.dp, background = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (project.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = project.avatarUrl,
                                contentDescription = null,
                                modifier = Modifier.size(76.dp).clip(RoundedCornerShape(22.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(76.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MaterialSymbol(R.drawable.ic_ms_code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LText(project.language.ifBlank { "CODE" }.uppercase(), color = MaterialTheme.colorScheme.primary, size = 11, weight = FontWeight.Bold)
                            LText(project.name, size = 25, maxLines = 2)
                        }
                    }
                }
                LText(
                    project.description.ifBlank { tr(settings, "descriptionUnavailable") },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 15
                )
                if (project.topics.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        project.topics.take(12).forEach { topic ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    topic,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(R.drawable.ic_ms_star, project.stars.toString(), tr(settings, "stars")),
                        Triple(R.drawable.ic_ms_fork_right, project.forks.toString(), tr(settings, "forks")),
                        Triple(R.drawable.ic_ms_bug_report, project.openIssues.toString(), tr(settings, "issues"))
                    ).forEach { (icon, value, label) ->
                        LCard(
                            modifier = Modifier.weight(1f),
                            radius = 20.dp,
                            padding = 12.dp
                        ) {
                            MaterialSymbol(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            LText(value, size = 22)
                            LText(label, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11, maxLines = 1)
                        }
                    }
                }
                LCard(radius = 20.dp, padding = 15.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        LText(tr(settings, "languageField"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                        LText(project.language.ifBlank { "Code" }, weight = FontWeight.Bold, size = 12)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        LText(tr(settings, "updated"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                        LText(localizedDate(project.updatedAt, settings.language), weight = FontWeight.Bold, size = 12)
                    }
                }
                demoUri?.let { uri ->
                    LSecondaryButton(tr(settings, "demo")) {
                        openExternal(uri.toString())
                        onClose()
                    }
                }
                LPrimaryButton(tr(settings, "openProject"), {
                    openExternal(project.htmlUrl)
                    onClose()
                }, trailing = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlogScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    LaunchedEffect(Unit) { if (state.blogPosts.isEmpty()) vm.refreshBlog() }

    PullToRefreshBox(
        isRefreshing = state.loadingBlog,
        onRefresh = { vm.refreshBlog() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { ScreenHeader(tr(settings, "blog"), settings, vm) }
            if (state.loadingBlog) item { repeat(2) { BlogSkeleton(settings.animations) } }
            if (!state.loadingBlog && state.blogPosts.isEmpty()) {
                item { EmptyState(if (state.lastError != null) R.drawable.ic_ms_cloud_off else R.drawable.ic_ms_article, state.lastError ?: tr(settings, "noPublished")) }
                item { LPrimaryButton(tr(settings, "retry"), { vm.refreshBlog() }) }
            }
            items(state.blogPosts, key = { it.id }) { post ->
                BlogTile(post = post, settings = settings, onClick = { nav.navigate("blog/${Uri.encode(post.slug)}") })
            }
        }
    }
}

@Composable
fun BlogTile(post: BlogPost, settings: AppSettings, onClick: () -> Unit) {
    LCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), radius = 28.dp, padding = 0.dp, contentSpacing = 0.dp) {
        val coverImage = resolvedApiImage(post.coverUrl)
        if (coverImage != null) {
            AsyncImage(
                model = coverImage,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(190.dp),
                contentScale = ContentScale.Crop
            )
        } else {
            Surface(modifier = Modifier.fillMaxWidth().height(190.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Box(contentAlignment = Alignment.Center) { MaterialSymbol(R.drawable.ic_ms_article, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp)) }
            }
        }
        Column(modifier = Modifier.height(158.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LText(post.title, size = 23, maxLines = 2)
            if (post.excerpt.isNotBlank()) LText(post.excerpt, size = 14, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LText(localizedDate(post.publishedAt, settings.language), size = 12, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (post.views > 0) LText("◉ ${post.views}", size = 12, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                MaterialSymbol(R.drawable.ic_ms_arrow_forward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlogDetailScreen(vm: AppViewModel, settings: AppSettings, slug: String, nav: NavController) {
    var post by remember(slug) { mutableStateOf<BlogPost?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    val refreshPost: () -> Unit = {
        if (slug.isBlank()) {
            loading = false
            error = tr(settings, "postNotFound")
        } else {
            loading = true
            error = null
            vm.loadBlogPost(slug) { result, message ->
                if (result != null) {
                    post = result
                    error = null
                } else {
                    error = message ?: tr(settings, "loadError")
                }
                loading = false
            }
        }
    }
    LaunchedEffect(slug) { refreshPost() }

    PullToRefreshBox(
        isRefreshing = loading && post != null,
        onRefresh = refreshPost,
        modifier = Modifier.fillMaxSize()
    ) {
        if (loading && post == null) {
            Column(
                Modifier.fillMaxSize().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                BlogSkeleton(settings.animations)
            }
        } else if (post == null) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                EmptyState(R.drawable.ic_ms_cloud_off, error ?: tr(settings, "loadError"))
                BackPill(tr(settings, "back"), { nav.popBackStack() })
            }
        } else {
            val article = post!!
            val articleContent = article.content
            val wordCount = articleContent.trim().split(Regex("\\s+")).count { it.isNotBlank() }
            val readMinutes = maxOf(1, (wordCount + 199) / 200)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { ScreenHeader(tr(settings, "blog"), settings, vm) }
                item { BackPill(tr(settings, "backBlog"), { nav.popBackStack() }) }
                item {
                    LCard(radius = 30.dp, padding = 22.dp) {
                        LText(article.title, size = 34)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LText(localizedDate(article.publishedAt, settings.language), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                            LText("$readMinutes ${tr(settings, "readMinutes")}", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                            error?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
                            if (article.views > 0) {
                                LText("${article.views} ${tr(settings, "views")}", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                            }
                        }
                        resolvedApiImage(article.coverUrl)?.let { cover ->
                            AsyncImage(
                                model = cover,
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(20.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        BlogContentText(articleContent)
                        LPrimaryButton(tr(settings, "backToBlog"), { nav.popBackStack() })
                    }
                }
            }
        }
    }
}

private val blogHtmlTagPattern = Regex(
    """</?\s*(?:p|br|strong|em|u|s|h[1-4]|ul|ol|li|blockquote|code|pre|a)(?:\s|/?>)""",
    RegexOption.IGNORE_CASE
)

@Composable
private fun BlogContentText(content: String) {
    val linkColor = MaterialTheme.colorScheme.primary
    if (blogHtmlTagPattern.containsMatchIn(content)) {
        val richContent = remember(content, linkColor) {
            AnnotatedString.fromHtml(
                htmlString = content,
                linkStyles = TextLinkStyles(
                    style = SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline
                    )
                )
            )
        }
        Text(
            text = richContent,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = com.luxjson.ui.theme.LuxFont,
            fontSize = 16.sp,
            lineHeight = 28.sp
        )
    } else {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        content.split(Regex("\\n{2,}")).forEach { block ->
            val text = block.trim()
            if (text.isNotEmpty()) {
                val headingLevel = when {
                    text.startsWith("#### ") -> 4
                    text.startsWith("### ") -> 3
                    text.startsWith("## ") -> 2
                    text.startsWith("# ") -> 1
                    else -> 0
                }
                when {
                    headingLevel > 0 -> {
                        val heading = text.drop(headingLevel + 1)
                        LText(
                            heading,
                            size = when (headingLevel) {
                                1 -> 30
                                2 -> 25
                                3 -> 21
                                else -> 18
                            },
                            weight = FontWeight.Bold,
                            modifier = Modifier.padding(
                                top = when (headingLevel) {
                                    4 -> 14.dp
                                    3 -> 16.dp
                                    else -> 18.dp
                                },
                                bottom = when (headingLevel) {
                                    1 -> 12.dp
                                    2 -> 10.dp
                                    3 -> 8.dp
                                    else -> 7.dp
                                }
                            )
                        )
                    }
                    text.startsWith("> ") -> {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                modifier = Modifier.width(3.dp).heightIn(min = 25.dp),
                                shape = RoundedCornerShape(2.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {}
                            androidx.compose.material3.Text(
                                text = text.removePrefix("> ").replace("**", "").replace("`", ""),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = com.luxjson.ui.theme.LuxFont,
                                fontSize = 16.sp,
                                lineHeight = 25.sp
                            )
                        }
                    }
                    else -> {
                        androidx.compose.material3.Text(
                            text = text.replace("**", "").replace("`", ""),
                            modifier = Modifier.padding(bottom = 18.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = com.luxjson.ui.theme.LuxFont,
                            fontSize = 16.sp,
                            lineHeight = 28.sp
                        )
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunityScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var composer by rememberSaveable { mutableStateOf(false) }
    var content by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var reportTarget by rememberSaveable { mutableStateOf<Long?>(null) }
    var likingIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var reportBusy by rememberSaveable { mutableStateOf(false) }
    var reportError by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteTarget by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteBusy by rememberSaveable { mutableStateOf(false) }
    var deleteError by rememberSaveable { mutableStateOf<String?>(null) }
    var statusTitle by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.refreshCommunity() }
    Box(modifier = Modifier.fillMaxSize()) {
    PullToRefreshBox(
        isRefreshing = state.loadingCommunity,
        onRefresh = { vm.refreshCommunity() },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(tr(settings, "community"), settings, vm) }
        if (state.session == null) {
            item {
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MaterialSymbol(R.drawable.ic_ms_groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            LText(tr(settings, "loginRequired"), weight = FontWeight.Bold)
                            LText(tr(settings, "loginToInteract"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                        }
                        TextButton(onClick = { nav.navigate("login") }) { LText(tr(settings, "login"), color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
        if (state.loadingCommunity && state.communityPosts.isEmpty()) item { repeat(3) { FeedSkeleton(settings.animations) } }
        if (!state.loadingCommunity && state.communityPosts.isEmpty()) {
            item { EmptyState(R.drawable.ic_ms_forum, state.lastError ?: tr(settings, "noPosts")) }
            item { LPrimaryButton(tr(settings, "retry"), { vm.refreshCommunity() }) }
        }
        items(state.communityPosts, key = { it.id }) { post ->
            CommunityTile(
                post = post,
                settings = settings,
                onLike = {
                    if (state.session == null) {
                        nav.navigate("login")
                    } else if (post.id !in likingIds) {
                        likingIds = likingIds + post.id
                        vm.likePost(post.id) { message ->
                            likingIds = likingIds - post.id
                            if (message != null) {
                                statusTitle = tr(settings, "error")
                                status = message.ifBlank { tr(settings, "likeError") }
                            }
                        }
                    }
                },
                likeBusy = post.id in likingIds,
                canDelete = post.canDelete ||
                    state.session?.role == "admin" ||
                    (post.authorId != null && post.authorId == state.session?.id),
                onReport = {
                    if (state.session == null) nav.navigate("login")
                    else {
                        reportTarget = post.id
                        reportError = null
                    }
                },
                onDelete = {
                    deleteTarget = post.id
                    deleteError = null
                }
            )
        }
    }
    }
    if (state.session != null) {
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 16.dp).size(58.dp).clip(CircleShape).clickable(role = Role.Button) { composer = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                MaterialSymbol(R.drawable.ic_ms_add, contentDescription = tr(settings, "publish"), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
            }
        }
    }
    }
    if (composer) {
        Dialog(
            onDismissRequest = { if (!busy) composer = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .imePadding()
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                        radius = 30.dp,
                        padding = 20.dp,
                        background = MaterialTheme.colorScheme.surface
                    ) {
                        LText(tr(settings, "publish"), size = 25)
                        NativeTextField(
                            content,
                            { if (it.length <= 500) content = it },
                            tr(settings, "postPlaceholder"),
                            multiline = true,
                            minLines = 5,
                            modifier = Modifier.heightIn(min = 150.dp)
                        )
                        status?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
                        LText(
                            "${content.length}/500",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 11
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            LSecondaryButton(
                                tr(settings, "cancel"),
                                modifier = Modifier.weight(1f)
                            ) { composer = false }
                            LPrimaryButton(
                                if (busy) tr(settings, "publishing") else tr(settings, "publish"),
                                onClick = {
                                    busy = true
                                    vm.createPost(content) { error ->
                                        busy = false
                                        if (error == null) {
                                            composer = false
                                            content = ""
                                            status = null
                                        } else status = error
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !busy && content.isNotBlank(),
                                loading = busy
                            )
                        }
                    }
                }
            }
        }
    }
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { if (!deleteBusy) deleteTarget = null },
            title = { LText(tr(settings, "deletePost"), size = 23) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LText(deleteError ?: tr(settings, "deleteConfirm"), color = if (deleteError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(enabled = !deleteBusy, onClick = {
                    val target = deleteTarget ?: return@TextButton
                    deleteBusy = true
                    deleteError = null
                    vm.deleteCommunityPost(target) { message ->
                        deleteBusy = false
                        if (message == null) {
                            deleteTarget = null
                            statusTitle = tr(settings, "deletePost")
                            status = tr(settings, "deleteSuccess")
                        } else deleteError = message
                    }
                }) { LText(if (deleteBusy) tr(settings, "deleting") else tr(settings, "delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(enabled = !deleteBusy, onClick = { deleteTarget = null }) { LText(tr(settings, "cancel")) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(30.dp)
        )
    }
    if (reportTarget != null) {
        AlertDialog(
            onDismissRequest = { if (!reportBusy) reportTarget = null },
            title = { LText(tr(settings, "reportPost"), size = 23) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LText(
                        reportError ?: tr(settings, "reportConfirm"),
                        color = if (reportError != null) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = !reportBusy, onClick = {
                    val target = reportTarget ?: return@TextButton
                    reportBusy = true
                    reportError = null
                    vm.reportPost(target) { message ->
                        reportBusy = false
                        if (message == null) {
                            reportTarget = null
                            statusTitle = tr(settings, "reported")
                            status = tr(settings, "reportSuccess")
                        } else reportError = message.ifBlank { tr(settings, "reportError") }
                    }
                }) { LText(if (reportBusy) tr(settings, "sending") else tr(settings, "reportPost"), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(enabled = !reportBusy, onClick = { reportTarget = null }) { LText(tr(settings, "cancel")) } },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(30.dp)
        )
    }
    status?.takeIf { !composer && reportTarget == null }?.let {
        AlertDialog(onDismissRequest = { status = null }, title = { LText(statusTitle.ifBlank { tr(settings, "reportPost") }) }, text = { LText(it) }, confirmButton = { TextButton(onClick = { status = null }) { LText(tr(settings, "close")) } })
    }
}

@Composable
private fun CommunityTile(
    post: CommunityPost,
    settings: AppSettings,
    onLike: () -> Unit,
    likeBusy: Boolean,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean
) {
    LCard(modifier = Modifier.fillMaxWidth(), radius = 28.dp, padding = 17.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    LText(post.authorName.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, weight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    LText(post.authorName.ifBlank { tr(settings, "unknownUser") }, size = 14, weight = FontWeight.Bold, maxLines = 1)
                    if (post.isAdmin) SmallTag("ADMIN")
                    else if (post.registrationNumber.isNotBlank()) {
                        LText("#${post.registrationNumber}", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10)
                    }
                }
                LText(relativeCommunityDate(post.createdAt, settings.language), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10)
            }
        }
        LText(post.content, size = 15)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(
                modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, enabled = !likeBusy, onClick = onLike).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MaterialSymbol(if (post.likedByMe) R.drawable.ic_ms_favorite else R.drawable.ic_ms_favorite, contentDescription = tr(settings, "like"), tint = if (post.likedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                LText(post.likes.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
            }
            androidx.compose.material3.IconButton(onClick = onReport) {
                MaterialSymbol(R.drawable.ic_ms_flag, contentDescription = tr(settings, "reportPost"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            if (canDelete) androidx.compose.material3.IconButton(onClick = onDelete) {
                MaterialSymbol(R.drawable.ic_ms_delete, contentDescription = tr(settings, "deletePost"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    val openExternal = rememberOpenExternal()
    var query by rememberSaveable { mutableStateOf("") }
    var routesExpanded by rememberSaveable { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible
    val entries = listOf(
        listOf("appearance", "customization", "customizationDesc", "palette"),
        listOf("language", "language", "languageDesc", "language"),
        listOf("connections", "connectionsTitle", "connectionsDesc", "link"),
        listOf("updates", "updates", "updatesDesc", "update"),
        listOf("account", "accountTitle", "accountDesc", "account"),
        listOf("support", "supportTitle", "supportDesc", "favorite"),
        listOf("links", "linksTitle", "linksDesc", "public")
    ) + if (com.luxjson.BuildConfig.DEBUG) listOf(listOf("debug", "debug", "debug", "bug-report")) else emptyList()
    val filtered = entries.filter { (_, title, desc, _) ->
        val term = query.trim().lowercase()
        term.isEmpty() || (tr(settings, title) + " " + tr(settings, desc)).lowercase().contains(term)
    }
    PullToRefreshBox(
        isRefreshing = state.serverOnline == null,
        onRefresh = { vm.refreshStatus() },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = if (imeVisible) 24.dp else 135.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(tr(settings, "settings"), settings, vm) }
        item {
            NativeTextField(query, { query = it }, tr(settings, "searchSettings"), leading = R.drawable.ic_ms_search)
        }
        item {
            LCard(radius = 26.dp, padding = 17.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.serverOnline == null) {
                                CircularProgressIndicator(modifier = Modifier.size(21.dp), strokeWidth = 2.dp)
                            } else {
                                MaterialSymbol(
                                    if (state.serverOnline == true) R.drawable.ic_ms_cloud_done else R.drawable.ic_ms_cloud_off,
                                    contentDescription = null,
                                    tint = if (state.serverOnline == true) MaterialTheme.luxColors.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        LText(tr(settings, "serverStatus"), size = 15, weight = FontWeight.Bold)
                        LText(tr(settings, "serverEndpoint"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                    }
                    SmallTag(
                        if (state.serverOnline == true) tr(settings, "live")
                        else if (state.serverOnline == false) tr(settings, "down")
                        else tr(settings, "checking"),
                        if (state.serverOnline == true) MaterialTheme.luxColors.success else MaterialTheme.colorScheme.error
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    val workingRoutes = state.serverRoutes.count { it.status == "live" }
                    val summary = if (state.serverRoutes.isNotEmpty()) {
                        "$workingRoutes/${state.serverRoutes.size} ${tr(settings, "routesChecked")}"
                    } else {
                        tr(settings, "checking")
                    }
                    LText(summary, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11, modifier = Modifier.weight(1f))
                    state.serverLatencyMs?.let { LText("$it ms", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10) }
                    androidx.compose.material3.IconButton(onClick = { vm.refreshStatus() }) {
                        MaterialSymbol(
                            R.drawable.ic_ms_refresh,
                            contentDescription = tr(settings, "refresh"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    androidx.compose.material3.IconButton(onClick = { routesExpanded = !routesExpanded }) {
                        MaterialSymbol(
                            if (routesExpanded) R.drawable.ic_ms_keyboard_arrow_up else R.drawable.ic_ms_keyboard_arrow_down,
                            contentDescription = if (routesExpanded) tr(settings, "hideRoutes") else tr(settings, "showRoutes"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (routesExpanded) {
                    if (state.serverRoutes.isEmpty()) {
                        LText(
                            if (state.serverOnline == null) tr(settings, "checking") else tr(settings, "noRoutes"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 11
                        )
                    } else {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        state.serverRoutes.forEach { route ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(7.dp),
                                    shape = CircleShape,
                                    color = if (route.status == "live") MaterialTheme.luxColors.success else MaterialTheme.colorScheme.error
                                ) {}
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    LText("${route.method} ${route.endpoint}", size = 11, maxLines = 1)
                                    route.code?.let { LText("HTTP $it", size = 9, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    if (route.detail.isNotBlank()) LText(route.detail, size = 9, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                                SmallTag(
                                    if (route.status == "live") tr(settings, "live") else tr(settings, "down"),
                                    if (route.status == "live") MaterialTheme.luxColors.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
        items(filtered) { row ->
            SettingTile(
                title = tr(settings, row[1]),
                description = tr(settings, row[2]),
                iconName = row[3],
                onClick = { nav.navigate("settings/${row[0]}") }
            )
        }
        if (filtered.isEmpty()) item { EmptyState(R.drawable.ic_ms_search_off, tr(settings, "noResults")) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { openExternal("https://luxjson.is-a.dev") }) { LText(tr(settings, "portfolio"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11) }
                LText("·", color = MaterialTheme.colorScheme.outline)
                TextButton(onClick = { openExternal("https://api.luxjson.is-a.dev/docs") }) { LText(tr(settings, "apiSite"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11) }
            }
            Text(
                text = "Version ${com.luxjson.BuildConfig.VERSION_NAME}",
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                fontFamily = com.luxjson.ui.theme.LuxFont,
                fontSize = 11.sp
            )
        }
    }
    }
}

@Composable
private fun SettingTile(title: String, description: String, iconName: String, onClick: () -> Unit) {
    val icon = when (iconName) {
        "palette" -> R.drawable.ic_ms_palette
        "language" -> R.drawable.ic_ms_language
        "update" -> R.drawable.ic_ms_restart_alt
        "link" -> R.drawable.ic_ms_link
        "account" -> R.drawable.ic_ms_person
        "favorite" -> R.drawable.ic_ms_favorite
        "bug-report" -> R.drawable.ic_ms_bug_report
        else -> R.drawable.ic_ms_info
    }
    LCard(modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick), radius = 25.dp, padding = 15.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(46.dp)) {
                Box(contentAlignment = Alignment.Center) { MaterialSymbol(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                LText(title, size = 16)
                LText(description, size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            MaterialSymbol(R.drawable.ic_ms_arrow_forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsDetailScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, section: String, nav: NavController) {
    val openExternal = rememberOpenExternal()
    PullToRefreshBox(
        isRefreshing = if (section == "account") state.loadingUserPosts else state.serverOnline == null,
        onRefresh = { if (section == "account" && state.session?.role == "user") state.session?.id?.let(vm::loadUserPosts) else vm.refreshStatus() },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(sectionTitle(settings, section), settings, vm) }
        item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
        when (section) {
            "appearance" -> {
                item {
                    LCard(radius = 28.dp, padding = 19.dp) {
                        SwitchRow(
                            settings,
                            "materialYou",
                            settings.materialYou,
                            description = tr(settings, "materialDesc")
                        ) { vm.setMaterialYou(it) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        SwitchRow(
                            settings,
                            "amoled",
                            settings.amoledMode,
                            description = tr(settings, "amoledDesc")
                        ) { vm.setAmoledMode(it) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        LText(tr(settings, "theme"), weight = FontWeight.Bold)
                        ChoiceRow(settings, listOf("system", "light", "dark"), settings.themeMode) { vm.setTheme(it) }
                        LText(tr(settings, "accent"), weight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AccentColors.forEach { (name, color) ->
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics { contentDescription = "${tr(settings, "accent")}: $name" }
                                        .selectable(
                                            selected = settings.accent == name,
                                            role = Role.RadioButton,
                                            onClick = { vm.setAccent(name) }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        modifier = Modifier.size(38.dp),
                                        shape = CircleShape,
                                        color = color,
                                        border = if (settings.accent == name) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null
                                    ) {}
                                }
                            }
                        }
                    }
                }
                item {
                    LCard(radius = 28.dp, padding = 19.dp) {
                        LText(tr(settings, "navigation"), weight = FontWeight.Bold)
                        ChoiceRow(settings, listOf("floating", "classic"), settings.navigationStyle) { vm.setNavigation(it) }
                        LText(tr(settings, "density"), weight = FontWeight.Bold)
                        ChoiceRow(settings, listOf("compact", "comfortable"), settings.density) { vm.setDensity(it) }
                        SwitchRow(settings, "animations", settings.animations) { vm.setAnimations(it) }
                        LSecondaryButton(tr(settings, "reset")) { vm.resetAppearance() }
                    }
                }
            }
            "language" -> item {
                LCard(radius = 28.dp, padding = 19.dp) {
                    listOf("pt", "en", "es", "fr", "de", "it").forEach { language ->
                        ChoiceOption(Texts.languageLabel(language), settings.language == language) { vm.setLanguage(language) }
                    }
                }
            }

            "updates" -> item {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                var installPermissionRequired by rememberSaveable { mutableStateOf(false) }
                var installError by rememberSaveable { mutableStateOf<String?>(null) }
                val downloadedPath = state.downloadedUpdatePath
                val beginInstall: (String) -> Unit = { path ->
                    runCatching { UpdateInstaller.install(context, File(path)) }
                        .onSuccess { result ->
                            when (result) {
                                UpdateInstallResult.REQUESTED -> {
                                    installPermissionRequired = false
                                    installError = null
                                    vm.clearDownloadedUpdate()
                                }
                                UpdateInstallResult.PERMISSION_REQUIRED -> {
                                    installPermissionRequired = true
                                    installError = "allowUnknownSources"
                                }
                            }
                        }
                        .onFailure { error ->
                            installError = error.message ?: "Install request failed."
                        }
                }
                val currentBeginInstall by rememberUpdatedState(beginInstall)
                LaunchedEffect(downloadedPath) {
                    downloadedPath?.let { currentBeginInstall(it) }
                }
                DisposableEffect(lifecycleOwner, downloadedPath, installPermissionRequired) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME &&
                            installPermissionRequired &&
                            downloadedPath != null &&
                            UpdateInstaller.canInstallPackages(context)
                        ) {
                            currentBeginInstall(downloadedPath)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                LCard(radius = 28.dp, padding = 19.dp) {
                    LText(tr(settings, "updatesDesc"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13)
                    if (state.checkingUpdate) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            LText(tr(settings, "checkingUpdates"), size = 13)
                        }
                    }
                    state.updateCheckMessage?.let { message ->
                        LText(tr(settings, message), size = 13, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    state.updateError?.let { error ->
                        LText(error, size = 12, color = MaterialTheme.colorScheme.error)
                    }
                    installError?.let { message ->
                        LText(
                            if (message == "allowUnknownSources") tr(settings, message) else message,
                            size = 12,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (state.downloadingUpdate) {
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { state.updateDownloadProgress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        LText(
                            tr(settings, "updateDownloading") + " " + state.updateDownloadProgress + "%",
                            size = 12,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (downloadedPath != null) {
                        LText(tr(settings, "preparingInstaller"), size = 13, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LPrimaryButton(
                        if (state.checkingUpdate) tr(settings, "checkingUpdates") else tr(settings, "checkUpdates"),
                        { vm.checkForUpdate() },
                        enabled = !state.checkingUpdate && !state.downloadingUpdate && downloadedPath == null
                    )
                }
                if (state.update != null && !state.downloadingUpdate && downloadedPath == null) {
                    UpdateDialog(
                        update = state.update,
                        settings = settings,
                        onLater = { vm.dismissUpdate() },
                        onDownload = { vm.downloadUpdate() }
                    )
                }
            }
            "connections" -> item {
                var githubUsername by rememberSaveable(settings.githubUsername) {
                    mutableStateOf(settings.githubUsername)
                }
                var saving by rememberSaveable { mutableStateOf(false) }
                var saveError by rememberSaveable { mutableStateOf<String?>(null) }
                var saveStatus by rememberSaveable { mutableStateOf<String?>(null) }
                val normalizedUsername = GithubUsernamePolicy.normalize(githubUsername)
                val validUsername = GithubUsernamePolicy.isValid(githubUsername)

                LCard(radius = 28.dp, padding = 19.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MaterialSymbol(
                                    R.drawable.ic_ms_link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            LText(tr(settings, "connectionsTitle"), size = 17, weight = FontWeight.Bold)
                            LText(
                                tr(settings, "connectionsDesc"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 11
                            )
                        }
                    }
                    LText(tr(settings, "github"), weight = FontWeight.Bold, size = 13)
                    LText(
                        tr(settings, "githubDesc"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 11
                    )
                    NativeTextField(
                        value = githubUsername,
                        onValueChange = {
                            githubUsername = it.take(40)
                            saveError = null
                            saveStatus = null
                        },
                        placeholder = tr(settings, "githubUsername"),
                        leading = R.drawable.ic_ms_code,
                        username = true
                    )
                    if (validUsername) {
                        TextButton(
                            onClick = { openExternal("https://github.com/$normalizedUsername") }
                        ) {
                            LText(
                                "github.com/$normalizedUsername",
                                color = MaterialTheme.colorScheme.primary,
                                size = 12
                            )
                        }
                    }
                    saveError?.let {
                        LText(tr(settings, it), color = MaterialTheme.colorScheme.error, size = 12)
                    }
                    saveStatus?.let {
                        LText(tr(settings, it), color = MaterialTheme.colorScheme.primary, size = 12)
                    }
                    LPrimaryButton(
                        if (saving) tr(settings, "saving") else tr(settings, "save"),
                        onClick = {
                            saving = true
                            saveError = null
                            saveStatus = null
                            vm.saveGithubUsername(githubUsername) { error ->
                                saving = false
                                saveError = error
                                saveStatus = if (error == null) tr(settings, "saved") else null
                                if (error == null) githubUsername = normalizedUsername
                            }
                        },
                        enabled = !saving && validUsername,
                        loading = saving
                    )
                }
            }
            "account" -> item {
                val session = state.session
                if (session == null) {
                    LCard(radius = 28.dp, padding = 19.dp) {
                        LPrimaryButton(tr(settings, "login"), { nav.navigate("login") })
                        LSecondaryButton(tr(settings, "register")) { nav.navigate("register") }
                    }
                } else {
                    var name by rememberSaveable(session.id) { mutableStateOf(session.name) }
                    var username by rememberSaveable(session.id) { mutableStateOf(session.username) }
                    var avatar by rememberSaveable(session.id) { mutableStateOf(session.avatarUrl) }
                    var saving by rememberSaveable(session.id) { mutableStateOf(false) }
                    var saveError by rememberSaveable(session.id) { mutableStateOf<String?>(null) }
                    var saveStatus by rememberSaveable(session.id) { mutableStateOf<String?>(null) }
                    var deleteTarget by rememberSaveable(session.id) { mutableStateOf<Long?>(null) }
                    var deleteBusy by rememberSaveable(session.id) { mutableStateOf(false) }
                    LaunchedEffect(session.id, session.role) {
                        if (session.role == "user") session.id?.let(vm::loadUserPosts)
                    }
                    LCard(radius = 28.dp, padding = 19.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                            if (avatar.startsWith("https://")) {
                                AsyncImage(model = avatar, contentDescription = tr(settings, "avatarUrl"), modifier = Modifier.size(58.dp).clip(CircleShape))
                            } else {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(58.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        LText(name.take(1).uppercase().ifBlank { "?" }, color = MaterialTheme.colorScheme.primary, size = 23, weight = FontWeight.Bold)
                                    }
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                LText(name.ifBlank { username }, size = 22)
                                LText(if (session.role == "user") "@$username · #${session.registrationNumber}" else "@$username · admin", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                            }
                        }
                        if (session.role == "user") {
                            LText(tr(settings, "fullName"), size = 12, weight = FontWeight.Bold)
                            NativeTextField(name, { name = it.take(100) }, tr(settings, "fullName"))
                            LText(tr(settings, "username"), size = 12, weight = FontWeight.Bold)
                            NativeTextField(username, { username = it.take(50) }, tr(settings, "username"))
                            LText(tr(settings, "avatarUrl"), size = 12, weight = FontWeight.Bold)
                            NativeTextField(avatar, { avatar = it.take(2048) }, tr(settings, "avatarUrl"))
                            saveError?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
                            saveStatus?.let { LText(it, color = MaterialTheme.colorScheme.primary, size = 12) }
                            LPrimaryButton(if (saving) tr(settings, "saving") else tr(settings, "saveChanges"), {
                                saving = true
                                saveError = null
                                saveStatus = null
                                vm.updateProfile(name, username, avatar) { message ->
                                    saving = false
                                    saveError = message
                                    saveStatus = if (message == null) tr(settings, "saved") else null
                                }
                            }, enabled = !saving && name.isNotBlank() && username.isNotBlank(), loading = saving)
                        } else {
                            LPrimaryButton(tr(settings, "openPanel"), { nav.navigate("admin") })
                        }
                        LSecondaryButton(tr(settings, "logout")) {
                            vm.logout { nav.navigate("login") { popUpTo("home") } }
                        }
                    }
                    if (session.role == "user") {
                        LCard(radius = 28.dp, padding = 19.dp) {
                            SectionTitle(tr(settings, "myPosts"), size = 22)
                            if (state.loadingUserPosts) {
                                repeat(2) { FeedSkeleton(settings.animations) }
                            } else if (state.userPostsError != null) {
                                LText(
                                    state.userPostsError ?: tr(settings, "loadError"),
                                    color = MaterialTheme.colorScheme.error,
                                    size = 12
                                )
                                LSecondaryButton(tr(settings, "retry")) {
                                    session.id?.let(vm::loadUserPosts)
                                }
                            } else if (state.userPosts.isEmpty()) {
                                LText(tr(settings, "noPosts"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                            } else {
                                state.userPosts.forEach { post ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            LText(post.content, maxLines = 3)
                                            LText(post.createdAt.take(10), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10)
                                        }
                                        TextButton(onClick = { deleteTarget = post.id }, enabled = !deleteBusy) {
                                            LText(tr(settings, "deletePost"), color = MaterialTheme.colorScheme.error, size = 12)
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                                }
                            }
                        }
                        if (deleteTarget != null) {
                            AlertDialog(
                                onDismissRequest = { if (!deleteBusy) deleteTarget = null },
                                title = { LText(tr(settings, "deletePost")) },
                                text = { LText(tr(settings, "deleteConfirm"), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                confirmButton = {
                                    TextButton(enabled = !deleteBusy, onClick = {
                                        val target = deleteTarget ?: return@TextButton
                                        deleteBusy = true
                                        vm.deleteCommunityPost(target) { message ->
                                            deleteBusy = false
                                            deleteTarget = null
                                            saveError = message
                                            saveStatus = if (message == null) tr(settings, "saved") else null
                                        }
                                    }) { LText(tr(settings, "deletePost"), color = MaterialTheme.colorScheme.error) }
                                },
                                dismissButton = {
                                    TextButton(enabled = !deleteBusy, onClick = { deleteTarget = null }) { LText(tr(settings, "cancel")) }
                                },
                                containerColor = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(28.dp)
                            )
                        }
                    }
                }
            }
            "support" -> item {
                val openExternal = rememberOpenExternal()
                val context = LocalContext.current
                var pixCopied by rememberSaveable { mutableStateOf(false) }
                LCard(radius = 28.dp, padding = 19.dp) {
                    if (com.luxjson.BuildConfig.SUPPORT_PIX_KEY.isNotBlank()) {
                        LPrimaryButton(tr(settings, "supportPix"), {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("PIX", com.luxjson.BuildConfig.SUPPORT_PIX_KEY))
                            pixCopied = true
                        })
                    }
                    LPrimaryButton(tr(settings, "supportItch"), { openExternal("https://deadsml.itch.io/") })
                    LSecondaryButton(tr(settings, "supportGithub")) { openExternal("https://github.com/luxjson") }
                }
                if (pixCopied) {
                    AlertDialog(
                        onDismissRequest = { pixCopied = false },
                        title = { LText(tr(settings, "pixCopied"), size = 23) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                LText(tr(settings, "pixOnlyBrazil"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13)
                                LText(com.luxjson.BuildConfig.SUPPORT_PIX_KEY, size = 13, weight = FontWeight.Bold)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { pixCopied = false }) { LText("OK", color = MaterialTheme.colorScheme.primary) }
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(28.dp)
                    )
                }
            }
            "links" -> item {
                val openExternal = rememberOpenExternal()
                LCard(radius = 28.dp, padding = 19.dp) {
                    ExternalRow(tr(settings, "portfolio"), "https://luxjson.is-a.dev", openExternal)
                    ExternalRow(tr(settings, "apiSite"), "https://api.luxjson.is-a.dev", openExternal)
                    ExternalRow(tr(settings, "docs"), "https://api.luxjson.is-a.dev/docs", openExternal)
                    ExternalRow(tr(settings, "github"), "https://github.com/luxjson", openExternal)
                    ExternalRow("itch.io", "https://deadsml.itch.io", openExternal)
                }
            }
            "debug" -> item {
                val events by NativeDebugLog.events.collectAsState()
                val context = LocalContext.current
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                LCard(radius = 28.dp, padding = 19.dp) {
                    LText("Build: ${if (com.luxjson.BuildConfig.DEBUG) "debug" else "release"}")
                    LText("Package: com.luxjson")
                    LText("API: https://api.luxjson.is-a.dev/api", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                    LText("Network requests use bounded timeouts and only the configured HTTPS API host.", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                    LPrimaryButton(tr(settings, "refresh"), { vm.refreshStatus() })
                    LSecondaryButton("Copy diagnostic report", onClick = {
                        val report = NativeDebugLog.export().ifBlank { "No diagnostic events have been recorded." }
                        clipboard.setPrimaryClip(ClipData.newPlainText("luxjson diagnostics", report))
                    })
                    LSecondaryButton("Clear diagnostic history") { NativeDebugLog.clear() }
                }
                if (events.isEmpty()) {
                    EmptyState(R.drawable.ic_ms_bug_report, "No app errors or warnings have been recorded in this session.")
                } else {
                    LCard(radius = 24.dp, padding = 15.dp) {
                        SectionTitle("Recent events", "${events.size} events · newest first", size = 20)
                        events.asReversed().take(50).forEach { event ->
                            val time = DateTimeFormatter.ofPattern("HH:mm:ss")
                                .withZone(ZoneId.systemDefault())
                                .format(Instant.ofEpochMilli(event.timestamp))
                            LText("$time · ${event.level} · ${event.source}", size = 10, weight = FontWeight.Bold, color = if (event.level == "ERROR") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            LText(event.message, size = 12, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }
                }
            }
            else -> item { EmptyState(R.drawable.ic_ms_settings, tr(settings, "noResults")) }
        }
    }
    }
}

private fun sectionTitle(settings: AppSettings, section: String): String = tr(settings, when (section) {
    "appearance" -> "customization"
    "language" -> "language"
    "connections" -> "connectionsTitle"
    "updates" -> "updates"
    "account" -> "accountTitle"
    "support" -> "supportTitle"
    "links" -> "linksTitle"
    else -> "settings"
})

@Composable
private fun ChoiceRow(settings: AppSettings, values: List<String>, selected: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        values.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { value ->
                    ChoiceOption(
                        label = tr(settings, value),
                        selected = selected == value,
                        modifier = Modifier.weight(1f),
                        onClick = { onChange(value) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceOption(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            LText(label, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, size = 12, weight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

@Composable
private fun SwitchRow(
    settings: AppSettings,
    key: String,
    value: Boolean,
    description: String? = null,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = value, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            LText(tr(settings, key), weight = FontWeight.Bold)
            description?.let {
                LText(it, size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = value, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.session?.token, state.session?.role) {
        val session = state.session ?: return@LaunchedEffect
        nav.navigate(if (session.role == "admin") "admin" else "community") {
            popUpTo("home") { inclusive = false }
            launchSingleTop = true
        }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        Spacer(Modifier.height(20.dp))
        ScreenHeader(tr(settings, "login"), settings, vm, modifier = Modifier.padding(horizontal = 18.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LCard(radius = 32.dp, padding = 24.dp) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(62.dp)) {
                        Box(contentAlignment = Alignment.Center) { MaterialSymbol(R.drawable.ic_ms_lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
                    }
                    LText("luxjson", size = 38)
                    LText(tr(settings, "loginTitle"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13)
                    val canSubmitLogin = !busy && username.isNotBlank() && password.isNotEmpty()
                    val submitLogin: () -> Unit = {
                        if (canSubmitLogin) {
                            busy = true
                            error = null
                            vm.login(username, password) { session, message ->
                                busy = false
                                if (session == null) error = message
                            }
                        }
                    }
                    NativeTextField(username, { username = it }, tr(settings, "username"), username = true, settings = settings)
                    NativeTextField(
                        password,
                        { password = it },
                        tr(settings, "password"),
                        secure = true,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        settings = settings,
                        onDone = submitLogin
                    )
                    error?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
                    LPrimaryButton(if (busy) tr(settings, "entering") else tr(settings, "login"), submitLogin, enabled = canSubmitLogin, loading = busy)
                    TextButton(onClick = { nav.navigate("register") }) { LText("${tr(settings, "register")} →", color = MaterialTheme.colorScheme.primary, weight = FontWeight.Bold) }
                    BackPill(tr(settings, "back")) { nav.popBackStack() }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(vm: AppViewModel, settings: AppSettings, nav: NavController) {
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().imePadding()) {
        Spacer(Modifier.height(20.dp))
        ScreenHeader(tr(settings, "registerTitle"), settings, vm, modifier = Modifier.padding(horizontal = 18.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LCard(radius = 32.dp, padding = 24.dp) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(60.dp)) {
                        Box(contentAlignment = Alignment.Center) { MaterialSymbol(R.drawable.ic_ms_person_add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
                    }
                    val canSubmitRegister = !busy && name.isNotBlank() && username.isNotBlank() && password.isNotEmpty()
                    val submitRegister: () -> Unit = submit@{
                        if (!canSubmitRegister) return@submit
                        if (password != confirm) { error = tr(settings, "passwordMismatch"); return@submit }
                        busy = true
                        error = null
                        vm.register(name, username, password, confirm) { message ->
                            if (message == null) {
                                vm.login(username, password) { session, loginError ->
                                    busy = false
                                    if (session != null) nav.navigate(if (session.role == "admin") "admin" else "community") { popUpTo("home") }
                                    else nav.navigate("login") { popUpTo("home") }
                                }
                            } else {
                                busy = false
                                error = message
                            }
                        }
                    }
                    NativeTextField(name, { name = it }, tr(settings, "fullName"))
                    NativeTextField(username, { username = it }, tr(settings, "username"), username = true, settings = settings)
                    NativeTextField(password, { password = it }, tr(settings, "password"), secure = true, settings = settings)
                    NativeTextField(
                        confirm,
                        { confirm = it },
                        tr(settings, "confirmPassword"),
                        secure = true,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        settings = settings,
                        onDone = submitRegister
                    )
                    error?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
                    LPrimaryButton(if (busy) tr(settings, "saving") else tr(settings, "register"), submitRegister, enabled = canSubmitRegister, loading = busy)
                    TextButton(onClick = { nav.navigate("login") }) { LText("${tr(settings, "login")} →", color = MaterialTheme.colorScheme.primary) }
                    BackPill(tr(settings, "back")) { nav.popBackStack() }
                }
            }
        }
    }
}

@Composable
private fun NativeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    secure: Boolean = false,
    multiline: Boolean = false,
    minLines: Int = 1,
    leading: Int? = null,
    username: Boolean = false,
    imeAction: ImeAction = if (multiline) ImeAction.Default else ImeAction.Next,
    settings: AppSettings? = null,
    onDone: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val fieldScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    // Password fields hide input by default; the trailing toggle below lets the person
    // confirm what they typed, a baseline M3 text-field affordance this port was missing.
    var revealPassword by rememberSaveable(secure) { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    fieldScope.launch { bringIntoViewRequester.bringIntoView() }
                }
            },
        // M3 distinguishes `label` (persists once the field has content or focus) from
        // `placeholder` (disappears on first keystroke). Using placeholder alone meant the
        // field's name vanished as soon as someone started typing - a real usability gap,
        // worse on screen readers that don't announce a vanished placeholder on re-focus.
        label = { LText(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13) },
        singleLine = !multiline,
        minLines = minLines,
        visualTransformation = if (secure && !revealPassword) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = when {
            secure -> KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction)
            username -> KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                capitalization = KeyboardCapitalization.None,
                imeAction = imeAction
            )
            else -> KeyboardOptions(imeAction = imeAction)
        },
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
            onDone = {
                focusManager.clearFocus()
                onDone?.invoke()
            }
        ),
        leadingIcon = if (leading != null) ({ MaterialSymbol(leading, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }) else null,
        trailingIcon = if (secure) ({
            val description = if (settings != null) {
                tr(settings, if (revealPassword) "hidePassword" else "showPassword")
            } else if (revealPassword) "Hide password" else "Show password"
            IconButton(onClick = { revealPassword = !revealPassword }) {
                MaterialSymbol(
                    R.drawable.ic_ms_visibility,
                    contentDescription = description,
                    tint = if (revealPassword) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }) else null,
        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = com.luxjson.ui.theme.LuxFont, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedContainerColor = MaterialTheme.colorScheme.background,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun ExternalRow(label: String, url: String, open: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp)).clickable(role = Role.Button) { open(url) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LText(label)
        MaterialSymbol(R.drawable.ic_ms_open_in_new, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}


@Composable
fun NotFoundScreen(vm: AppViewModel, settings: AppSettings, nav: NavController) {
    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(tr(settings, "appName"), settings, vm)
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LText("404", size = 100, weight = FontWeight.Bold)
                LText(tr(settings, "notFound"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                LPrimaryButton(tr(settings, "goHome"), {
                    nav.navigate("home") {
                        popUpTo("home") { inclusive = true }
                        launchSingleTop = true
                    }
                }, trailing = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    LaunchedEffect(Unit) { vm.loadAdminDashboard() }
    PullToRefreshBox(
        isRefreshing = state.loadingAdmin,
        onRefresh = { vm.loadAdminDashboard() },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(tr(settings, "adminLabel"), settings, vm) }
        item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
        item { SectionTitle(tr(settings, "adminDashboard"), "${tr(settings, "hello")}, ${state.session?.username ?: "Admin"}.") }
        if (state.loadingAdmin) item { repeat(2) { FeedSkeleton(settings.animations) } }
        if (!state.loadingAdmin && state.lastError == null) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickStat(R.drawable.ic_ms_article, state.adminStats.published.toString(), tr(settings, "posts"), Modifier.weight(1f))
                QuickStat(R.drawable.ic_ms_visibility, state.adminStats.views.toString(), tr(settings, "postViews"), Modifier.weight(1f))
                QuickStat(R.drawable.ic_ms_article, state.adminStats.posts.toString(), tr(settings, "allPostsTitle"), Modifier.weight(1f))
            }
        }
        if (!state.loadingAdmin && state.lastError != null) item {
            LCard(radius = 28.dp, padding = 19.dp) {
                LText(state.lastError ?: tr(settings, "loadError"), color = MaterialTheme.colorScheme.error, size = 13)
                LSecondaryButton(tr(settings, "retry")) { vm.loadAdminDashboard() }
            }
        }
        item {
            LCard(radius = 28.dp, padding = 19.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    LText(tr(settings, "reportedPosts"), size = 22)
                    SmallTag(if (state.loadingAdmin || state.lastError != null) "—" else state.reportedPosts.size.toString())
                }
                LPrimaryButton(tr(settings, "reportedPosts"), { nav.navigate("admin/reports") })
            }
        }
        item {
            LCard(radius = 28.dp, padding = 19.dp) {
                LText(tr(settings, "management"), size = 22)
                LPrimaryButton(tr(settings, "allPosts"), { nav.navigate("admin/posts") })
                LSecondaryButton(tr(settings, "newPost")) { nav.navigate("admin/post/new") }
            }
        }
        item {
            LCard(radius = 28.dp, padding = 19.dp) {
                LText(tr(settings, "recentPosts"), size = 22)
                state.adminPosts.take(5).forEach { post ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            LText(post.title, weight = FontWeight.Bold, maxLines = 1)
                            LText(localizedDate(post.createdAt, settings.language).ifBlank { post.slug }, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10)
                        }
                        SmallTag(if (post.published) tr(settings, "published") else tr(settings, "draft"))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
                if (state.adminPosts.isEmpty() && !state.loadingAdmin && state.lastError == null) {
                    LText(tr(settings, "noPosts"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPostsScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var deleteTarget by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.loadAdminPosts() }
    PullToRefreshBox(
        isRefreshing = state.loadingAdmin,
        onRefresh = { vm.loadAdminPosts() },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { ScreenHeader(tr(settings, "adminLabel"), settings, vm) }
        item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
        item {
            PortfolioSectionHeader(
                title = tr(settings, "allPostsTitle"),
                description = tr(settings, "allPostsDesc")
            )
        }
        item { LPrimaryButton(tr(settings, "addPost"), { nav.navigate("admin/post/new") }, trailing = true) }
        if (state.loadingAdmin && state.adminPosts.isEmpty()) item { repeat(3) { FeedSkeleton(settings.animations) } }
        if (state.adminPosts.isEmpty() && !state.loadingAdmin) {
            item {
                EmptyState(
                    if (state.lastError != null) R.drawable.ic_ms_cloud_off else R.drawable.ic_ms_article,
                    state.lastError ?: tr(settings, "noPosts")
                )
                if (state.lastError != null) {
                    LPrimaryButton(tr(settings, "retry"), { vm.loadAdminPosts() })
                }
            }
        } else {
            state.lastError?.let { message -> item { LText(message, color = MaterialTheme.colorScheme.error, size = 12) } }
        }
        actionError?.let { message -> item { LText(message, color = MaterialTheme.colorScheme.error, size = 12) } }
        items(state.adminPosts, key = { it.id }) { post ->
            LCard(modifier = Modifier.fillMaxWidth(), radius = 26.dp, padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LText(post.title, size = 19, weight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2)
                    SmallTag(if (post.published) tr(settings, "published") else tr(settings, "draft"))
                }
                if (post.excerpt.isNotBlank()) LText(post.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12, maxLines = 2)
                LText(localizedDate(post.createdAt, settings.language).ifBlank { post.slug }, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LPrimaryButton(tr(settings, "edit"), { nav.navigate("admin/post/${post.id}") }, Modifier.weight(1f))
                    LSecondaryButton(
                        if (deleting == post.id) tr(settings, "deleting") else tr(settings, "delete"),
                        modifier = Modifier.weight(1f),
                        enabled = deleting == null
                    ) { if (deleting == null) deleteTarget = post.id }
                }
            }
        }
    }
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { if (deleting == null) deleteTarget = null },
            title = { LText(tr(settings, "delete")) },
            text = { LText(tr(settings, "confirmDelete"), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(enabled = deleting == null, onClick = {
                    val id = deleteTarget ?: return@TextButton
                    deleteTarget = null
                    deleting = id
                    actionError = null
                    vm.deleteAdminPost(id) { message ->
                        deleting = null
                        actionError = message?.takeIf { it.isNotBlank() }
                            ?: if (message != null) tr(settings, "deleteError") else null
                    }
                }) { LText(tr(settings, "delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = deleting == null, onClick = { deleteTarget = null }) { LText(tr(settings, "cancel")) } },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp)
        )
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPostFormScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, postId: String, nav: NavController) {
    val editingId = postId.toLongOrNull()
    var title by rememberSaveable(postId) { mutableStateOf("") }
    var excerpt by rememberSaveable(postId) { mutableStateOf("") }
    var content by rememberSaveable(postId) { mutableStateOf("") }
    var cover by rememberSaveable(postId) { mutableStateOf("") }
    var published by rememberSaveable(postId) { mutableStateOf(true) }
    var initialized by rememberSaveable(postId) { mutableStateOf(postId == "new") }
    var refreshing by rememberSaveable(postId) { mutableStateOf(false) }
    var saving by rememberSaveable(postId) { mutableStateOf(false) }
    var error by rememberSaveable(postId) { mutableStateOf<String?>(null) }

    val refreshPost: () -> Unit = {
        if (editingId != null && !refreshing) {
            refreshing = true
            error = null
            vm.loadAdminPost(editingId) { item, message ->
                if (item != null) {
                    title = item.title
                    excerpt = item.excerpt
                    content = item.content
                    cover = item.coverUrl
                    published = item.published
                    error = null
                } else {
                    error = message
                }
                initialized = true
                refreshing = false
            }
        }
    }
    LaunchedEffect(postId) {
        if (editingId != null && !initialized) refreshPost()
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = refreshPost,
        modifier = Modifier.fillMaxSize()
    ) {
        if (!initialized) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                repeat(2) { FeedSkeleton(settings.animations) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().imePadding(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                item { ScreenHeader(tr(settings, "adminLabel"), settings, vm) }
                item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
                item {
                    LCard(radius = 28.dp, padding = 20.dp) {
                        SectionTitle(if (editingId == null) tr(settings, "createPost") else tr(settings, "editPost"), size = 25)
                        LText(tr(settings, "title"), size = 12, weight = FontWeight.Bold)
                        NativeTextField(title, { title = it.take(180) }, tr(settings, "titlePlaceholder"))
                        LText(tr(settings, "excerpt"), size = 12, weight = FontWeight.Bold)
                        NativeTextField(excerpt, { excerpt = it.take(500) }, tr(settings, "excerptPlaceholder"), multiline = true, minLines = 2)
                        LText(tr(settings, "cover"), size = 12, weight = FontWeight.Bold)
                        NativeTextField(cover, { cover = it.take(2048) }, "https://example.com/cover.jpg")
                        LText(tr(settings, "content"), size = 12, weight = FontWeight.Bold)
                        NativeTextField(content, { content = it.take(80_000) }, tr(settings, "contentPlaceholder"), multiline = true, minLines = 8)
                        SwitchRow(settings, "publishedLabel", published) { published = it }
                        error?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
                        LPrimaryButton(if (saving) tr(settings, "saving") else if (editingId == null) tr(settings, "create") else tr(settings, "update"), {
                            saving = true
                            error = null
                            vm.saveAdminPost(editingId, title, excerpt, content, cover, published) { message ->
                                saving = false
                                if (message == null) nav.navigate("admin/posts") { popUpTo("admin") { inclusive = false }; launchSingleTop = true } else error = message
                            }
                        }, enabled = !saving && title.isNotBlank() && content.isNotBlank(), loading = saving)
                        LSecondaryButton(tr(settings, "cancel")) { nav.popBackStack() }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReportsScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var busyId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.loadReportedPosts() }
    PullToRefreshBox(
        isRefreshing = state.loadingReports,
        onRefresh = { vm.loadReportedPosts() },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(tr(settings, "reportedPosts"), settings, vm) }
        item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
        if (state.loadingReports && state.reportedPosts.isEmpty()) item { repeat(3) { FeedSkeleton(settings.animations) } }
        if (state.reportedPosts.isEmpty() && !state.loadingReports) {
            item {
                EmptyState(
                    if (state.lastError != null) R.drawable.ic_ms_cloud_off else R.drawable.ic_ms_check_circle,
                    state.lastError ?: tr(settings, "noReports")
                )
                if (state.lastError != null) {
                    LPrimaryButton(tr(settings, "retry"), { vm.loadReportedPosts() })
                }
            }
        } else if (state.lastError != null) {
            item {
                LCard(radius = 20.dp, padding = 14.dp) {
                    LText(state.lastError ?: tr(settings, "loadError"), color = MaterialTheme.colorScheme.error, size = 12)
                    LSecondaryButton(tr(settings, "retry")) { vm.loadReportedPosts() }
                }
            }
        }
        error?.let { message -> item { LText(message, color = MaterialTheme.colorScheme.error, size = 12) } }
        items(state.reportedPosts, key = { it.reportId }) { report ->
            LCard(modifier = Modifier.fillMaxWidth(), radius = 28.dp, padding = 17.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            LText(report.authorName.take(1).uppercase().ifBlank { "?" }, color = MaterialTheme.colorScheme.primary, weight = FontWeight.Bold)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LText(report.authorName, weight = FontWeight.Bold, maxLines = 1)
                        LText((if (report.isAdminPost) "ADMIN" else "#${report.registrationNumber}") + " · " + localizedDate(report.createdAt, settings.language), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10)
                    }
                }
                LText(report.content, size = 15)
                LCard(radius = 16.dp, padding = 12.dp, background = MaterialTheme.colorScheme.background) {
                    LText(report.reportReason.ifBlank { tr(settings, "reported") }, size = 12)
                    LText("${tr(settings, "reporter")}: ${report.reporterName.ifBlank { "—" }} · " + localizedDate(report.reportedAt, settings.language), size = 10, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LPrimaryButton(
                        if (busyId == report.id) tr(settings, "sending") else tr(settings, "approvePost"),
                        {
                            busyId = report.id
                            error = null
                            vm.moderatePost(report.id, "approve") { message ->
                                busyId = null
                                error = message
                            }
                        },
                        Modifier.weight(1f),
                        enabled = busyId == null && !state.loadingReports
                    )
                    LSecondaryButton(
                        if (busyId == report.id) tr(settings, "sending") else tr(settings, "removePost"),
                        modifier = Modifier.weight(1f),
                        enabled = busyId == null && !state.loadingReports
                    ) {
                        busyId = report.id
                        error = null
                        vm.moderatePost(report.id, "remove") { message ->
                            busyId = null
                            error = message
                        }
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ContactDialog(vm: AppViewModel, settings: AppSettings, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var sending by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { if (!sending) onClose() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = null
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val maxSheetHeight = maxHeight * if (WindowInsets.isImeVisible) 0.94f else 0.72f
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = maxSheetHeight).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    LText(tr(settings, "contactTitle"), size = 27, modifier = Modifier.weight(1f))
                    androidx.compose.material3.IconButton(onClick = { if (!sending) onClose() }, enabled = !sending) {
                        MaterialSymbol(R.drawable.ic_ms_close, contentDescription = tr(settings, "close"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(26.dp))
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NativeTextField(name, { name = it.take(100) }, tr(settings, "name"))
                    NativeTextField(email, { email = it.take(254) }, tr(settings, "email"))
                    NativeTextField(subject, { subject = it.take(180) }, tr(settings, "subject"))
                    NativeTextField(message, { message = it.take(8000) }, tr(settings, "message"), multiline = true, minLines = 6)
                    status?.let { LText(it, color = if (it == tr(settings, "sent")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, size = 12) }
                    LPrimaryButton(
                        if (sending) tr(settings, "sending") else tr(settings, "send"),
                        onClick = {
                            sending = true
                            status = null
                            vm.sendContactEmail(name, email, subject, message) { error ->
                                sending = false
                                if (error == null) {
                                    status = tr(settings, "sent")
                                    name = ""
                                    email = ""
                                    subject = ""
                                    message = ""
                                } else status = error
                            }
                        },
                        enabled = !sending && name.isNotBlank() && email.contains("@") && message.isNotBlank(),
                        loading = sending
                    )
                }
            }
        }
    }
}
