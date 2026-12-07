package com.luxjson.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.luxjson.data.AppSettings
import com.luxjson.data.AppUiState
import com.luxjson.data.BlogPost
import com.luxjson.data.CommunityPost
import com.luxjson.data.Project
import com.luxjson.ui.theme.AccentColors
import com.luxjson.viewmodel.AppViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun tr(settings: AppSettings, key: String) = Texts.get(settings.language, key)

@Composable
private fun ScreenHeader(
    title: String,
    settings: AppSettings,
    showActions: Boolean = true
) {
    var infoVisible by rememberSaveable { mutableStateOf(false) }
    var contactVisible by rememberSaveable { mutableStateOf(false) }
    AppHeader(
        title = title,
        contactLabel = tr(settings, "contact"),
        infoLabel = tr(settings, "info"),
        onContact = { contactVisible = true },
        onInfo = { infoVisible = true },
        showActions = showActions,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
    if (infoVisible) {
        InfoDialog(
            title = tr(settings, "appName"),
            description = tr(settings, "infoText"),
            closeLabel = tr(settings, "close"),
            repositoryLabel = tr(settings, "repository"),
            onClose = { infoVisible = false }
        )
    }
    if (contactVisible) ContactDialog(settings = settings, onClose = { contactVisible = false })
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
private fun QuickStat(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    LCard(modifier = modifier, radius = 20.dp, padding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
            LText(label, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
        }
        LText(value, size = 27)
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
    var info by rememberSaveable { mutableStateOf(false) }
    var contact by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 115.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            AppHeader(
                title = tr(settings, "appName"),
                contactLabel = tr(settings, "contact"),
                infoLabel = tr(settings, "info"),
                onContact = { contact = true },
                onInfo = { info = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().height(350.dp),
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
                        modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp)).clickable { nav.navigate("projects") },
                        shape = RoundedCornerShape(27.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LText(tr(settings, "projects"), color = MaterialTheme.colorScheme.onPrimary, weight = FontWeight.Bold)
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
        item {
            SectionTitle(tr(settings, "quickAccess"))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickLink(Icons.Default.Code, tr(settings, "projects"), tr(settings, "projectsDesc"), { nav.navigate("projects") }, Modifier.weight(1f))
                QuickLink(Icons.Default.People, tr(settings, "community"), tr(settings, "communityDesc"), { nav.navigate("community") }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickLink(Icons.Default.Article, tr(settings, "blog"), tr(settings, "blogDesc"), { nav.navigate("blog") }, Modifier.weight(1f))
                QuickLink(Icons.Default.Tune, tr(settings, "settings"), tr(settings, "settingsDesc"), { nav.navigate("settings") }, Modifier.weight(1f))
            }
        }
        item {
            LCard(radius = 30.dp, padding = 21.dp) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    LText(tr(settings, "builtWithPurpose"), size = 27, modifier = Modifier.weight(1f))
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
                        }
                    }
                }
                LText(tr(settings, "overviewDesc"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13)
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    QuickStat(Icons.Default.Code, state.profile?.publicRepos?.toString() ?: "—", tr(settings, "projectsStat"), Modifier.weight(1f))
                    QuickStat(Icons.Default.Article, "03", tr(settings, "postsStat"), Modifier.weight(1f))
                }
            }
        }
        item { SectionTitle(tr(settings, "ideasIntoReality")) }
        item {
            Column {
                BuildItem("01", tr(settings, "software"), tr(settings, "softwareDesc"), Icons.Default.Code)
                BuildItem("02", tr(settings, "communityBuild"), tr(settings, "communityBuildDesc"), Icons.Default.People)
                BuildItem("03", tr(settings, "web"), tr(settings, "webDesc"), Icons.Default.Language)
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).clickable { nav.navigate("projects") },
                color = MaterialTheme.colorScheme.onSurface
            ) {
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    LText(tr(settings, "seeWhatBuilding"), size = 31, color = MaterialTheme.colorScheme.surface)
                    LText(tr(settings, "featuredDesc"), size = 13, color = MaterialTheme.colorScheme.surfaceVariant)
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                }
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LText(tr(settings, "appName"), size = 31)
                LText(tr(settings, "homeShort"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallTag("GitHub", MaterialTheme.colorScheme.primary)
                    SmallTag("Instagram", MaterialTheme.colorScheme.primary)
                    SmallTag("LinkedIn", MaterialTheme.colorScheme.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { openExternal("https://github.com/luxjson") }) { LText("GitHub", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = { openExternal("https://instagram.com/luxjson") }) { LText("Instagram", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = { openExternal("https://www.linkedin.com/company/luxjson") }) { LText("LinkedIn", color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
    if (info) {
        InfoDialog(
            title = tr(settings, "appName"),
            description = tr(settings, "infoText"),
            closeLabel = tr(settings, "close"),
            repositoryLabel = tr(settings, "repository"),
            onClose = { info = false }
        )
    }
    if (contact) ContactDialog(settings = settings, onClose = { contact = false })
}

@Composable
private fun BuildItem(
    number: String,
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(45.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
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
fun ProjectsScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var selected by remember { mutableStateOf<Project?>(null) }
    LaunchedEffect(Unit) { if (state.projects.isEmpty()) vm.refreshProjects() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 115.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(tr(settings, "projects"), settings) }
        item {
            SectionTitle(
                tr(settings, "projects"),
                tr(settings, "projectsDesc")
            )
        }
        if (state.loadingProjects) item { LoadingState(tr(settings, "loadingProjects")) }
        if (!state.loadingProjects && state.projects.isEmpty()) {
            item { EmptyState(Icons.Default.Code, state.lastError ?: tr(settings, "noProjects")) }
            item { LPrimaryButton(tr(settings, "retry"), { vm.refreshProjects() }) }
        }
        items(state.projects, key = { it.id }) { project ->
            ProjectTile(project = project, onClick = { selected = project })
        }
    }
    selected?.let { project -> ProjectDialog(project, settings, onClose = { selected = null }) }
}

@Composable
private fun ProjectTile(project: Project, onClick: () -> Unit) {
    LCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), radius = 28.dp, padding = 0.dp) {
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
                    AsyncImage(model = project.avatarUrl, contentDescription = null, modifier = Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)))
                } else {
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), modifier = Modifier.size(58.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    LText(project.language.ifBlank { "CODE" }.uppercase(), color = MaterialTheme.colorScheme.primary, size = 10, weight = FontWeight.Bold)
                    LText(project.name, size = 22, maxLines = 1)
                }
                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Column(modifier = Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LText(project.description.ifBlank { "—" }, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 14, maxLines = 3)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LText("★ ${project.stars}", size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LText("⑂ ${project.forks}", size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LText("● ${project.openIssues}", size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ProjectDialog(project: Project, settings: AppSettings, onClose: () -> Unit) {
    val openExternal = rememberOpenExternal()
    AlertDialog(
        onDismissRequest = onClose,
        title = { LText(project.name.replace("-", " "), size = 27) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                if (project.avatarUrl.isNotBlank()) AsyncImage(model = project.avatarUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(20.dp)))
                LText(project.description.ifBlank { tr(settings, "descriptionUnavailable") }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTag("★ ${project.stars}")
                    SmallTag("⑂ ${project.forks}")
                    SmallTag("● ${project.openIssues}")
                }
                LText("${tr(settings, "languageField")}: ${project.language.ifBlank { "Code" }}", size = 12)
                LText("${tr(settings, "updated")}: ${project.updatedAt.take(10).ifBlank { "—" }}", size = 12)
            }
        },
        confirmButton = {
            TextButton(onClick = { openExternal(project.htmlUrl); onClose() }) { LText(tr(settings, "openProject"), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = { TextButton(onClick = onClose) { LText(tr(settings, "close")) } },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp)
    )
}

@Composable
fun BlogScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    LaunchedEffect(Unit) { if (state.blogPosts.isEmpty()) vm.refreshBlog() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 115.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(tr(settings, "blog"), settings) }
        item { SectionTitle(tr(settings, "blogNews"), tr(settings, "blogDesc")) }
        if (state.loadingBlog) item { LoadingState(tr(settings, "loadingPosts")) }
        if (!state.loadingBlog && state.blogPosts.isEmpty()) {
            item { EmptyState(if (state.lastError != null) Icons.Default.CloudOff else Icons.Default.Article, state.lastError ?: tr(settings, "noPublished")) }
            item { LPrimaryButton(tr(settings, "retry"), { vm.refreshBlog() }) }
        }
        items(state.blogPosts, key = { it.id }) { post ->
            BlogTile(post = post, settings = settings, onClick = { nav.navigate("blog/${Uri.encode(post.slug)}") })
        }
    }
}

@Composable
private fun BlogTile(post: BlogPost, settings: AppSettings, onClick: () -> Unit) {
    LCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), radius = 28.dp, padding = 0.dp) {
        if (post.coverUrl.startsWith("https://")) {
            AsyncImage(model = post.coverUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().height(190.dp))
        } else {
            Surface(modifier = Modifier.fillMaxWidth().height(190.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Article, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp)) }
            }
        }
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LText(post.title, size = 23, maxLines = 2)
            if (post.excerpt.isNotBlank()) LText(post.excerpt, size = 14, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LText(post.publishedAt.take(10).ifBlank { "—" }, size = 12, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (post.views > 0) LText("◉ ${post.views}", size = 12, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun BlogDetailScreen(vm: AppViewModel, settings: AppSettings, slug: String, nav: NavController) {
    var post by remember(slug) { mutableStateOf<BlogPost?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    LaunchedEffect(slug) {
        if (slug.isBlank()) { loading = false; error = tr(settings, "postNotFound") }
        else vm.loadBlogPost(slug) { result, message -> post = result; error = message; loading = false }
    }
    if (loading) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            LoadingState(tr(settings, "loadingPost"))
        }
    } else if (post == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            EmptyState(Icons.Default.CloudOff, error ?: tr(settings, "loadError"))
            BackPill(tr(settings, "back"), { nav.popBackStack() })
        }
    } else {
        val article = post!!
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { ScreenHeader(tr(settings, "blog"), settings) }
            item { BackPill(tr(settings, "backBlog"), { nav.popBackStack() }) }
            item {
                LCard(radius = 30.dp, padding = 22.dp) {
                    LText(article.title, size = 34)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LText(article.publishedAt.take(10), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                        LText("${article.views} ${tr(settings, "views")}", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                    }
                    if (article.coverUrl.startsWith("https://")) {
                        AsyncImage(model = article.coverUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(20.dp)))
                    }
                    MarkdownText(article.content)
                    LPrimaryButton(tr(settings, "backToBlog"), { nav.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun MarkdownText(content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        content.split(Regex("\\n{2,}")).forEach { block ->
            val text = block.trim()
            if (text.isNotEmpty()) {
                val heading = text.startsWith("#")
                LText(
                    text.removePrefix("#### ").removePrefix("### ").removePrefix("## ").removePrefix("# ").removePrefix("> ").replace("**", ""),
                    size = if (heading) 21 else 16,
                    weight = if (heading) FontWeight.Bold else FontWeight.Normal,
                    color = if (text.startsWith("> ")) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun CommunityScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var composer by rememberSaveable { mutableStateOf(false) }
    var content by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.refreshCommunity() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader(tr(settings, "community"), settings) }
        if (state.session == null) {
            item {
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            LText(tr(settings, "loginRequired"), weight = FontWeight.Bold)
                            LText(tr(settings, "loginToInteract"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                        }
                        TextButton(onClick = { nav.navigate("login") }) { LText(tr(settings, "login"), color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
        if (state.loadingCommunity) item { LoadingState(tr(settings, "loading")) }
        if (!state.loadingCommunity && state.communityPosts.isEmpty()) {
            item { EmptyState(Icons.Default.Forum, state.lastError ?: tr(settings, "noPosts")) }
            item { LPrimaryButton(tr(settings, "retry"), { vm.refreshCommunity() }) }
        }
        items(state.communityPosts, key = { it.id }) { post ->
            CommunityTile(
                post = post,
                settings = settings,
                onLike = { vm.likePost(post.id) },
                onReport = { status = tr(settings, "reportPost") + " · #" + post.id },
                onDelete = { vm.deleteCommunityPost(post.id) }
            )
        }
    }
    if (state.session != null) {
        Surface(
            modifier = Modifier.padding(end = 22.dp, bottom = 104.dp).size(58.dp).clip(CircleShape).clickable { composer = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, contentDescription = tr(settings, "publish"), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
            }
        }
    }
    if (composer) {
        AlertDialog(
            onDismissRequest = { if (!busy) composer = false },
            title = { LText(tr(settings, "publish"), size = 25) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NativeTextField(content, { if (it.length <= 500) content = it }, tr(settings, "postPlaceholder"), multiline = true, minLines = 5)
                    LText("${content.length}/500", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                    status?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy && content.isNotBlank(), onClick = {
                    busy = true
                    vm.createPost(content) { error -> busy = false; if (error == null) { composer = false; content = ""; status = null } else status = error }
                }) { LText(if (busy) tr(settings, "publishing") else tr(settings, "publish"), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { composer = false }) { LText(tr(settings, "cancel")) } },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(30.dp)
        )
    }
    status?.takeIf { !composer }?.let {
        AlertDialog(onDismissRequest = { status = null }, title = { LText(tr(settings, "reportPost")) }, text = { LText(it) }, confirmButton = { TextButton(onClick = { status = null }) { LText(tr(settings, "close")) } })
    }
}

@Composable
private fun CommunityTile(
    post: CommunityPost,
    settings: AppSettings,
    onLike: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit
) {
    LCard(modifier = Modifier.fillMaxWidth(), radius = 28.dp, padding = 17.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    LText(post.authorName.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, weight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LText(post.authorName.ifBlank { tr(settings, "unknownUser") }, size = 14, weight = FontWeight.Bold, maxLines = 1)
                LText("#${post.registrationNumber} · ${post.createdAt.take(10)}", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10)
            }
            if (post.isAdmin) SmallTag("ADMIN")
        }
        LText(post.content, size = 15)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onLike).padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(if (post.likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = tr(settings, "like"), tint = if (post.likedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                LText(post.likes.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
            }
            Icon(Icons.Default.Flag, contentDescription = tr(settings, "reportPost"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp).clickable(onClick = onReport))
            if (post.canDelete) Icon(Icons.Default.DeleteOutline, contentDescription = tr(settings, "deletePost"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(21.dp).clickable(onClick = onDelete))
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    val openExternal = rememberOpenExternal()
    var query by rememberSaveable { mutableStateOf("") }
    val entries = listOf(
        listOf("appearance", "customization", "customizationDesc", "palette"),
        listOf("language", "language", "languageDesc", "language"),
        listOf("connections", "connectionsTitle", "connectionsDesc", "link"),
        listOf("account", "accountTitle", "accountDesc", "account"),
        listOf("support", "supportTitle", "supportDesc", "favorite"),
        listOf("links", "linksTitle", "linksDesc", "public")
    ) + if (com.luxjson.BuildConfig.DEBUG) listOf(listOf("debug", "debug", "debug", "bug-report")) else emptyList()
    val filtered = entries.filter { (_, title, desc, _) ->
        val term = query.trim().lowercase()
        term.isEmpty() || (tr(settings, title) + " " + tr(settings, desc)).lowercase().contains(term)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 115.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(tr(settings, "settings"), settings) }
        item {
            NativeTextField(query, { query = it }, tr(settings, "searchSettings"), leading = Icons.Default.Search)
        }
        item {
            LCard(radius = 26.dp, padding = 17.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(if (state.serverOnline == true) Icons.Default.CloudDone else Icons.Default.CloudOff, contentDescription = null, tint = if (state.serverOnline == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        LText(tr(settings, "serverStatus"), size = 15, weight = FontWeight.Bold)
                        LText(tr(settings, "serverEndpoint"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11)
                    }
                    SmallTag(if (state.serverOnline == true) tr(settings, "live") else if (state.serverOnline == false) tr(settings, "down") else tr(settings, "checking"), if (state.serverOnline == true) Color(0xFF2E9A61) else MaterialTheme.colorScheme.error)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LText(state.serverLatencyMs?.let { "$it ms · ${tr(settings, "routesChecked")}" } ?: tr(settings, "checking"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.Refresh, contentDescription = tr(settings, "refresh"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp).clickable { vm.refreshStatus() })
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
        if (filtered.isEmpty()) item { EmptyState(Icons.Default.SearchOff, tr(settings, "noResults")) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { openExternal("https://luxjson.is-a.dev") }) { LText(tr(settings, "portfolio"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11) }
                LText("·", color = MaterialTheme.colorScheme.outline)
                TextButton(onClick = { openExternal("https://api.luxjson.is-a.dev/docs") }) { LText(tr(settings, "apiSite"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 11) }
            }
            LText("Version 1.0.2", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 10, modifier = Modifier.fillMaxWidth(),)
        }
    }
}

@Composable
private fun SettingTile(title: String, description: String, iconName: String, onClick: () -> Unit) {
    val icon = when (iconName) {
        "palette" -> Icons.Default.Palette
        "language" -> Icons.Default.Language
        "link" -> Icons.Default.Link
        "account" -> Icons.Default.Person
        "favorite" -> Icons.Default.FavoriteBorder
        "bug-report" -> Icons.Default.BugReport
        else -> Icons.Default.Info
    }
    LCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), radius = 25.dp, padding = 15.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(46.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                LText(title, size = 16)
                LText(description, size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsDetailScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, section: String, nav: NavController) {\n    val openExternal = rememberOpenExternal()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(sectionTitle(settings, section), settings) }
        item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
        when (section) {
            "appearance" -> item {
                LCard(radius = 28.dp, padding = 19.dp) {
                    SectionTitle(tr(settings, "customization"), tr(settings, "customizationDesc"), size = 23)
                    LText(tr(settings, "materialYou"), weight = FontWeight.Bold)
                    LText(tr(settings, "materialDesc"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                    SwitchRow(settings, "materialYou", settings.materialYou) { vm.setMaterialYou(it) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    LText(tr(settings, "theme"), weight = FontWeight.Bold)
                    ChoiceRow(settings, listOf("system", "light", "dark"), settings.themeMode) { vm.setTheme(it) }
                    LText(tr(settings, "accent"), weight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        AccentColors.forEach { (name, color) ->
                            Surface(
                                modifier = Modifier.size(38.dp).clip(CircleShape).clickable { vm.setAccent(name) },
                                shape = CircleShape,
                                color = color,
                                border = if (settings.accent == name) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null
                            ) {}
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    LText(tr(settings, "navigation"), weight = FontWeight.Bold)
                    ChoiceRow(settings, listOf("floating", "classic"), settings.navigationStyle) { vm.setNavigation(it) }
                    LText(tr(settings, "density"), weight = FontWeight.Bold)
                    ChoiceRow(settings, listOf("compact", "comfortable"), settings.density) { vm.setDensity(it) }
                    SwitchRow(settings, "animations", settings.animations) { vm.setAnimations(it) }
                    LSecondaryButton(tr(settings, "reset")) { vm.resetAppearance() }
                }
            }
            "language" -> item {
                LCard(radius = 28.dp, padding = 19.dp) {
                    SectionTitle(tr(settings, "language"), tr(settings, "languageDesc"), size = 23)
                    listOf("pt", "en", "es", "fr", "de", "it").forEach { language ->
                        ChoiceOption(Texts.languageLabel(language), settings.language == language) { vm.setLanguage(language) }
                    }
                }
            }
            "connections" -> item {
                var github by rememberSaveable(settings.githubUsername) { mutableStateOf(settings.githubUsername) }
                LCard(radius = 28.dp, padding = 19.dp) {
                    SectionTitle(tr(settings, "connectionsTitle"), tr(settings, "connectionsDesc"), size = 23)
                    LText(tr(settings, "github"), weight = FontWeight.Bold)
                    NativeTextField(github, { github = it }, tr(settings, "githubUsername"))
                    TextButton(onClick = { openExternal("https://github.com/${github.trim().removePrefix("@").ifBlank { "luxjson" }}") }) { LText("github.com/${github.trim().removePrefix("@").ifBlank { "luxjson" }}", color = MaterialTheme.colorScheme.primary) }
                    LPrimaryButton(tr(settings, "save"), { vm.setGithubUsername(github) })
                }
            }
            "account" -> item {
                LCard(radius = 28.dp, padding = 19.dp) {
                    SectionTitle(tr(settings, "accountTitle"), tr(settings, "accountDesc"), size = 23)
                    if (state.session == null) {
                        LPrimaryButton(tr(settings, "login"), { nav.navigate("login") })
                        LSecondaryButton(tr(settings, "register")) { nav.navigate("register") }
                    } else {
                        LText("${state.session.name.ifBlank { state.session.username }}", size = 22)
                        LText("@${state.session.username} · ${state.session.role}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (state.session.role == "admin") {
                            LPrimaryButton(tr(settings, "openPanel"), { nav.navigate("admin") })
                        }
                        LSecondaryButton(tr(settings, "logout")) { vm.logout { nav.navigate("login") { popUpTo("home") } } }
                    }
                }
            }
            "support" -> item {
                val openExternal = rememberOpenExternal()
                LCard(radius = 28.dp, padding = 19.dp) {
                    SectionTitle(tr(settings, "supportTitle"), tr(settings, "supportDesc"), size = 23)
                    LPrimaryButton(tr(settings, "supportItch"), { openExternal("https://deadsml.itch.io/") })
                    LSecondaryButton(tr(settings, "supportGithub")) { openExternal("https://github.com/luxjson") }
                }
            }
            "links" -> item {
                val openExternal = rememberOpenExternal()
                LCard(radius = 28.dp, padding = 19.dp) {
                    SectionTitle(tr(settings, "linksTitle"), tr(settings, "linksDesc"), size = 23)
                    ExternalRow(tr(settings, "portfolio"), "https://luxjson.is-a.dev", openExternal)
                    ExternalRow(tr(settings, "apiSite"), "https://api.luxjson.is-a.dev", openExternal)
                    ExternalRow(tr(settings, "docs"), "https://api.luxjson.is-a.dev/docs", openExternal)
                    ExternalRow(tr(settings, "github"), "https://github.com/luxjson", openExternal)
                }
            }
            "debug" -> item {
                LCard(radius = 28.dp, padding = 19.dp) {
                    SectionTitle("Debug mode", "Native Android diagnostics", size = 23)
                    LText("Build: ${if (com.luxjson.BuildConfig.DEBUG) "debug" else "release"}")
                    LText("Package: com.luxjson")
                    LText("API: https://api.luxjson.is-a.dev/api", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                    LText("Network requests use timeouts and only the configured HTTPS API host.", color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12)
                    LPrimaryButton(tr(settings, "refresh"), { vm.refreshStatus() })
                }
            }
            else -> item { EmptyState(Icons.Default.Settings, tr(settings, "noResults")) }
        }
    }
}

private fun sectionTitle(settings: AppSettings, section: String): String = tr(settings, when (section) {
    "appearance" -> "customization"
    "language" -> "language"
    "connections" -> "connectionsTitle"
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
        modifier = modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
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
private fun SwitchRow(settings: AppSettings, key: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            LText(tr(settings, key), weight = FontWeight.Bold)
            if (key == "animations") LText(tr(settings, "animations"), size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
fun LoginScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        ScreenHeader(tr(settings, "login"), settings)
        LCard(radius = 32.dp, padding = 24.dp) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(62.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
            }
            LText("luxjson", size = 38)
            LText(tr(settings, "loginTitle"), color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13)
            NativeTextField(username, { username = it }, tr(settings, "username"))
            NativeTextField(password, { password = it }, tr(settings, "password"), secure = true)
            error?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
            LPrimaryButton(if (busy) tr(settings, "entering") else tr(settings, "login"), {
                busy = true
                error = null
                vm.login(username, password) { session, message ->
                    busy = false
                    if (session != null) nav.navigate(if (session.role == "admin") "admin" else "community") { popUpTo("home") }
                    else error = message
                }
            }, enabled = !busy && username.isNotBlank() && password.isNotEmpty())
            TextButton(onClick = { nav.navigate("register") }) { LText("${tr(settings, "register")} →", color = MaterialTheme.colorScheme.primary, weight = FontWeight.Bold) }
            BackPill(tr(settings, "back"), { nav.popBackStack() })
        }
    }
}

@Composable
fun RegisterScreen(vm: AppViewModel, settings: AppSettings, nav: NavController) {
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.Center) {
        ScreenHeader(tr(settings, "registerTitle"), settings)
        LCard(radius = 32.dp, padding = 24.dp) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(60.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
            }
            LText(tr(settings, "registerTitle"), size = 34)
            NativeTextField(name, { name = it }, tr(settings, "fullName"))
            NativeTextField(username, { username = it }, tr(settings, "username"))
            NativeTextField(password, { password = it }, tr(settings, "password"), secure = true)
            NativeTextField(confirm, { confirm = it }, tr(settings, "confirmPassword"), secure = true)
            error?.let { LText(it, color = MaterialTheme.colorScheme.error, size = 12) }
            LPrimaryButton(if (busy) tr(settings, "saving") else tr(settings, "register"), {
                if (password != confirm) { error = tr(settings, "passwordMismatch"); return@LPrimaryButton }
                busy = true
                error = null
                vm.register(name, username, password, confirm) { message ->
                    busy = false
                    if (message == null) nav.navigate("login") { popUpTo("home") } else error = message
                }
            }, enabled = !busy && name.isNotBlank() && username.isNotBlank() && password.isNotEmpty())
            TextButton(onClick = { nav.navigate("login") }) { LText("${tr(settings, "login")} →", color = MaterialTheme.colorScheme.primary) }
            BackPill(tr(settings, "back"), { nav.popBackStack() })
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
    leading: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { LText(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 13) },
        singleLine = !multiline,
        minLines = minLines,
        visualTransformation = if (secure) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = if (secure) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        leadingIcon = if (leading != null) ({ Icon(leading, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }) else null,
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
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable { open(url) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LText(label)
        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun InsomniaScreen(settings: AppSettings, nav: NavController) {
    val openExternal = rememberOpenExternal()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 34.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item { ScreenHeader(tr(settings, "insomnia"), settings) }
        item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
        item {
            Surface(shape = RoundedCornerShape(30.dp), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth().height(300.dp)) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.Bottom) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(62.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
                    }
                    Spacer(Modifier.height(20.dp))
                    LText("PROJECT", size = 11, color = MaterialTheme.colorScheme.primaryContainer, weight = FontWeight.Bold)
                    LText(tr(settings, "insomnia"), size = 46, color = MaterialTheme.colorScheme.surface)
                    LText(tr(settings, "insomniaSlogan"), size = 14, color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
        item {
            LCard(radius = 24.dp, padding = 17.dp) {
                LText("API WORKSPACE", weight = FontWeight.Bold)
                listOf("GET /api/health", "GET /api/blog/posts", "POST /api/auth/login").forEach {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SmallTag(it.substringBefore(" "))
                        LText(it.substringAfter(" "), size = 12)
                    }
                }
                LText(tr(settings, "insomniaDesc"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                LPrimaryButton(tr(settings, "docs"), { openExternal("https://api.luxjson.is-a.dev/docs") })
            }
        }
        item { LSecondaryButton(tr(settings, "openInsomnia")) { openExternal("https://somiari.itch.io/insomnia") } }
    }
}

@Composable
fun AdminScreen(vm: AppViewModel, settings: AppSettings, state: AppUiState, nav: NavController) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader(tr(settings, "adminLabel"), settings) }
        item { BackPill(tr(settings, "back"), { nav.popBackStack() }) }
        item { SectionTitle(tr(settings, "adminDashboard"), "${tr(settings, "hello")}, ${state.session?.username ?: "Admin"}.") }
        item {
            LCard(radius = 28.dp, padding = 19.dp) {
                LText(tr(settings, "management"), size = 22)
                LPrimaryButton(tr(settings, "allPosts"), { nav.navigate("admin/posts") })
                LSecondaryButton(tr(settings, "reportedPosts")) { nav.navigate("admin/reports") }
            }
        }
    }
}

@Composable
fun AdminPostsScreen(vm: AppViewModel, settings: AppSettings, nav: NavController) {
    LCard(modifier = Modifier.fillMaxSize().padding(18.dp), radius = 28.dp, padding = 20.dp) {
        LText(tr(settings, "allPostsTitle"), size = 27)
        LText("The native admin editor is being ported and is not active yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        BackPill(tr(settings, "back"), { nav.popBackStack() })
    }
}

@Composable
fun AdminReportsScreen(settings: AppSettings, nav: NavController) {
    LCard(modifier = Modifier.fillMaxSize().padding(18.dp), radius = 28.dp, padding = 20.dp) {
        LText(tr(settings, "reportedPosts"), size = 27)
        LText(tr(settings, "noReports"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        BackPill(tr(settings, "back"), { nav.popBackStack() })
    }
}

@Composable
private fun ContactDialog(settings: AppSettings, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { LText(tr(settings, "contactTitle"), size = 25) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NativeTextField(name, { name = it }, tr(settings, "name"))
                NativeTextField(email, { email = it }, tr(settings, "email"))
                NativeTextField(subject, { subject = it }, tr(settings, "subject"))
                NativeTextField(message, { message = it }, tr(settings, "message"), multiline = true, minLines = 4)
                LText(when (settings.language) { "pt" -> "Seu aplicativo de e-mail será aberto para revisar e enviar a mensagem."; "es" -> "Se abrirá tu aplicación de correo para revisar y enviar el mensaje."; "fr" -> "Votre application de messagerie s’ouvrira pour envoyer le message."; "de" -> "Ihre E-Mail-App wird geöffnet, damit Sie die Nachricht senden können."; "it" -> "Si aprirà l’app email per inviare il messaggio."; else -> "Your email app will open so you can review and send the message." }, size = 11, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_SUBJECT, subject.ifBlank { "luxjson contact" })
                    putExtra(Intent.EXTRA_TEXT, "Name: $name\nEmail: $email\n\n$message")
                }
                runCatching { context.startActivity(intent) }
                onClose()
            }, enabled = name.isNotBlank() && email.contains("@") && message.isNotBlank()) {
                LText(tr(settings, "send"), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onClose) { LText(tr(settings, "cancel")) } },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp)
    )
}

