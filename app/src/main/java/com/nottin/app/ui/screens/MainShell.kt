package com.nottin.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.*
import com.nottin.app.ui.components.BottomBar
import com.nottin.app.ui.components.GlowBackground
import com.nottin.app.ui.components.IconTile
import com.nottin.app.ui.components.popClickable
import com.nottin.app.ui.components.popNavTransition
import com.nottin.app.ui.theme.NColors

/** Pages opened on top of the 5 tabs. */
sealed interface Page {
    data class WorkDetail(val id: String) : Page
    data class EditWork(val id: String? = null, val clientId: String? = null) : Page
    data class ClientDetail(val id: String) : Page
    data class EditExpense(val id: String? = null) : Page
    data object Menu : Page
    data object Notifications : Page
    data object Admin : Page
    data object Summary : Page
    data object Privacy : Page
    data object Appearance : Page
    data object Help : Page
    data object About : Page
}

/** All the user's data, kept live from Firestore. */
class AppData {
    var clients by mutableStateOf<List<Client>>(emptyList())
    var works by mutableStateOf<List<Work>>(emptyList())
    var expenses by mutableStateOf<List<Expense>>(emptyList())
    var notices by mutableStateOf<List<Notice>>(emptyList())
    var updateNotice by mutableStateOf<Notice?>(null)
    var loaded by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun client(id: String) = clients.find { it.id == id }
    fun work(id: String) = works.find { it.id == id }
    fun clientName(w: Work) = client(w.clientId)?.name ?: w.clientName
    fun worksOf(clientId: String) = works.filter { it.clientId == clientId }
    fun isActive(c: Client) = worksOf(c.id).any { !it.finished || it.pending > 0 }

    val welcomeNotice: Notice
        get() {
            val firstName = Repo.user?.displayName?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "there"
            return Notice(
                id = "default_welcome",
                title = "Welcome to Nottin, $firstName! 👋",
                body = "Thanks for joining Nottin! Track your clients, pending works, cash received, expenses, client invoices, and monthly printouts all in one place. Check Help & Support for the user catalogue anytime.",
                type = "thanks",
                createdAt = Prefs.welcomeAt.coerceAtLeast(1L),
            )
        }

    val allNotices: List<Notice>
        get() = (notices + listOfNotNull(updateNotice) + welcomeNotice).sortedByDescending { it.createdAt }

    val unreadNotices: Int
        get() = allNotices.count { it.createdAt > Prefs.noticesSeenAt && it.createdAt > Prefs.noticesClearedAt }
}

class Nav(val push: (Page) -> Unit, val pop: () -> Unit, val goTab: (Int) -> Unit)

@Composable
fun MainShell(onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val data = remember { AppData() }

    var pendingUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    val askNotificationPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !WorkReminderScheduler.hasNotificationPermission(ctx)) {
            askNotificationPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val latest = runCatching { AppUpdater.fetchLatestRelease(ctx) }.getOrNull()
        if (latest != null) {
            data.updateNotice = Notice(
                id = "release_${latest.versionName}",
                title = if (latest.isNewer) "Update Available • v${latest.versionName}" else "What's New in v${latest.versionName}",
                body = latest.description,
                type = "update",
                createdAt = latest.publishedAt,
            )
            if (latest.isNewer) {
                pendingUpdate = latest
                AppUpdater.notifyUpdateIfNeeded(ctx, latest)
            }
        }
    }

    DisposableEffect(Unit) {
        val regs = listOf(
            Repo.listenClients({ data.clients = it; data.loaded = true; data.error = null }, { data.error = it }),
            Repo.listenWorks({ data.works = it }, { data.error = it }),
            Repo.listenExpenses({ data.expenses = it }, { data.error = it }),
            Repo.listenNotices { data.notices = it },
        )
        onDispose { regs.forEach { it.remove() } }
    }

    LaunchedEffect(data.works, data.loaded, Prefs.reminderEnabled, Prefs.reminderMinutes) {
        if (data.loaded || data.works.isNotEmpty()) {
            WorkReminderScheduler.sync(ctx, data.works)
        }
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var stack by remember { mutableStateOf(listOf<Page>()) }
    var quickMenu by remember { mutableStateOf(false) }
    var addClientDialog by remember { mutableStateOf(false) }
    val nav = Nav(
        push = { quickMenu = false; stack = stack + it },
        pop = { quickMenu = false; stack = stack.dropLast(1) },
        goTab = { quickMenu = false; tab = it; stack = emptyList() },
    )
    BackHandler(enabled = quickMenu || stack.isNotEmpty() || tab != 0) {
        when {
            quickMenu -> quickMenu = false
            stack.isNotEmpty() -> stack = stack.dropLast(1)
            else -> tab = 0
        }
    }

    GlowBackground {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().imePadding()) {
                    val topPage = stack.lastOrNull()
                    AnimatedContent(
                        targetState = topPage to tab,
                        transitionSpec = popNavTransition(),
                        label = "shellNav",
                    ) { (p, activeTab) ->
                        when (p) {
                            null -> when (activeTab) {
                                0 -> HomeTab(data, nav)
                                1 -> ExpensesTab(data, nav)
                                2 -> WorksTab(data, nav)
                                3 -> ClientsTab(data, nav)
                                else -> InsightsTab(data)
                            }
                            is Page.WorkDetail -> WorkDetailPage(data, p.id, nav)
                            is Page.EditWork -> EditWorkPage(data, p.id, p.clientId, nav)
                            is Page.ClientDetail -> ClientDetailPage(data, p.id, nav)
                            is Page.EditExpense -> EditExpensePage(data, p.id, nav)
                            Page.Menu -> MenuPage(data, nav, onLogout)
                            Page.Notifications -> NotificationsPage(data, nav)
                            Page.Admin -> AdminScreen(data, onBack = nav.pop)
                            Page.Summary -> SummaryPage(data, nav)
                            Page.Privacy -> PrivacyPage(data, nav, onLogout)
                            Page.Appearance -> AppearancePage(nav)
                            Page.Help -> HelpPage(nav)
                            Page.About -> AboutPage(nav)
                        }
                    }
                }
                BottomBar(
                    selected = if (stack.isEmpty()) tab else -1,
                    onSelect = { nav.goTab(it) },
                    onAddClick = { quickMenu = !quickMenu },
                )
            }

            if (quickMenu) {
                Box(
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { quickMenu = false },
                )
            }

            AnimatedVisibility(
                visible = quickMenu,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 94.dp, start = 24.dp, end = 24.dp),
                enter = scaleIn(
                    initialScale = 0.85f,
                    transformOrigin = TransformOrigin(0.5f, 1f),
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                ) + fadeIn(tween(150)),
                exit = scaleOut(
                    targetScale = 0.88f,
                    transformOrigin = TransformOrigin(0.5f, 1f),
                    animationSpec = tween(120),
                ) + fadeOut(tween(120)),
            ) {
                val p = NColors.palette
                val menuShape = RoundedCornerShape(24.dp)
                Column(
                    Modifier.widthIn(max = 260.dp).fillMaxWidth()
                        .clip(menuShape)
                        .background(Brush.verticalGradient(p.cardGradient))
                        .border(1.dp, Brush.linearGradient(p.heroBorder), menuShape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QuickBarItem(Icons.Outlined.WorkOutline, "Add Work") { nav.push(Page.EditWork()) }
                    QuickBarItem(Icons.Outlined.Layers, "All Works") { nav.goTab(2) }
                    QuickBarItem(Icons.Outlined.AccountBalanceWallet, "Add Expense") { nav.push(Page.EditExpense()) }
                    QuickBarItem(Icons.Outlined.PersonAdd, "Add Client") { quickMenu = false; addClientDialog = true }
                }
            }
        }
    }

    if (addClientDialog) {
        ClientDialog(
            onDismiss = { addClientDialog = false },
            onSave = { name, phone ->
                Repo.saveClient(Client(Repo.newId(), name, phone))
                addClientDialog = false
            },
        )
    }

    pendingUpdate?.let { u ->
        AppUpdateDialog(u) { pendingUpdate = null }
    }
}

@Composable
private fun QuickBarItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).popClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, 36.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}
