package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.OfficeRepository
import com.example.model.Client
import com.example.model.OfficeRole
import com.example.ui.AuthScreen
import com.example.ui.OfficeViewModel
import com.example.ui.components.StatusPill
import com.example.ui.screens.AccountingScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.DailyReportsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DocumentsScreen
import com.example.ui.screens.EngineersScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmsScreen
import com.example.ui.signOutUser
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SurveyingOfficeTheme
import com.example.util.LocalSettingsStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SurveyingOfficeTheme {
                AppRoot()
            }
        }
    }
}

private data class NavDestination(val route: String, val label: String, val icon: ImageVector)

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            OfficeAppShell(
                currentUserId = user.uid,
                displayName = user.displayName
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfficeAppShell(currentUserId: String, displayName: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: OfficeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                OfficeViewModel(
                    repository = OfficeRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName,
                    localSettingsStore = LocalSettingsStore(app)
                )
            }
        }
    )

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val engineers by viewModel.engineers.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val dailyReports by viewModel.dailyReports.collectAsStateWithLifecycle()
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val smsLogs by viewModel.smsLogs.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val officeUsers by viewModel.officeUsers.collectAsStateWithLifecycle()
    val smsConfig by viewModel.smsConfig.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val role = OfficeRole.safeValueOf(profile?.activeRole)
    val metrics = remember(engineers, attendance, orders, payments, expenses) {
        viewModel.computeMetrics(engineers, attendance, orders, payments, expenses)
    }

    var currentRoute by remember { mutableStateOf("dashboard") }
    var orderFilter by remember { mutableStateOf<String?>(null) }
    var prefillClient by remember { mutableStateOf<Client?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val primaryBottomTabs = remember(role) {
        buildList {
            add(NavDestination("dashboard", "داشبورد", Icons.Filled.Dashboard))
            add(NavDestination("orders", "سفارش‌ها", Icons.Filled.Assignment))
            add(NavDestination("clients", "مشتریان", Icons.Filled.People))
            if (role != OfficeRole.ENGINEER) {
                add(NavDestination("accounting", "مالی", Icons.Filled.AccountBalanceWallet))
            } else {
                add(NavDestination("daily_reports", "گزارش", Icons.Filled.Description))
            }
            add(NavDestination("more", "بیشتر", Icons.Filled.Apps))
        }
    }

    val railDestinations = remember(role) {
        buildList {
            add(NavDestination("dashboard", "داشبورد", Icons.Filled.Dashboard))
            add(NavDestination("orders", "سفارش‌ها", Icons.Filled.Assignment))
            add(NavDestination("clients", "مشتریان", Icons.Filled.People))
            add(NavDestination("engineers", "مهندسین", Icons.Filled.Engineering))
            add(NavDestination("attendance", "حضور و غیاب", Icons.Filled.AccessTime))
            add(NavDestination("daily_reports", "گزارش روزانه", Icons.Filled.Description))
            if (role != OfficeRole.ENGINEER) {
                add(NavDestination("accounting", "حسابداری", Icons.Filled.AccountBalanceWallet))
                add(NavDestination("sms", "پیامک", Icons.Filled.Sms))
            }
            add(NavDestination("documents", "اسناد", Icons.Filled.FolderOpen))
            add(NavDestination("settings", "تنظیمات", Icons.Filled.ManageAccounts))
        }
    }

    val topLevelRoutes = remember(primaryBottomTabs) { primaryBottomTabs.map { it.route }.toSet() }
    val isSubRoute = currentRoute !in topLevelRoutes

    BackHandler(enabled = currentRoute != "dashboard") {
        currentRoute = if (isSubRoute) "more" else "dashboard"
    }

    val routeTitle = when (currentRoute) {
        "dashboard" -> profile?.officeName ?: "دفتر نقشه‌برداری"
        "orders" -> "سفارش‌ها و گردش کار"
        "clients" -> "مشتریان و ارباب‌رجوع"
        "engineers" -> "مهندسین و پرسنل"
        "attendance" -> "حضور و غیاب"
        "daily_reports" -> "گزارش روزانه مهندسین"
        "accounting" -> "حسابداری، هزینه و سود و زیان"
        "documents" -> "بایگانی اسناد و فایل‌ها"
        "sms" -> "پنل پیامک خودکار"
        "settings" -> "تنظیمات و پشتیبان‌گیری"
        "more" -> "سایر بخش‌ها"
        else -> "دفتر نقشه‌برداری"
    }

    val doSignOut: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = routeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        if (isSubRoute && !useRail) {
                            IconButton(onClick = { currentRoute = "more" }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = Color.White)
                            }
                        }
                    },
                    actions = {
                        StatusPill(
                            text = role.label,
                            bgColor = EmeraldBright.copy(alpha = 0.22f),
                            textColor = Color.White,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyPrimary)
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = Color.White) {
                        primaryBottomTabs.forEach { dest ->
                            val selected = currentRoute == dest.route || (dest.route == "more" && isSubRoute)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    orderFilter = null
                                    currentRoute = dest.route
                                },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyPrimary,
                                    selectedTextColor = NavyPrimary,
                                    indicatorColor = NavyLightContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = Color.White) {
                        railDestinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = {
                                    orderFilter = null
                                    currentRoute = dest.route
                                },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentRoute) {
                        "dashboard" -> DashboardScreen(
                            profile = profile,
                            role = role,
                            metrics = metrics,
                            auditLogs = auditLogs,
                            onNavigateOrders = { filter ->
                                orderFilter = filter
                                currentRoute = "orders"
                            },
                            onNavigateAccounting = { if (role != OfficeRole.ENGINEER) currentRoute = "accounting" },
                            onNavigateEngineers = { currentRoute = "engineers" },
                            onNavigateAttendance = { currentRoute = "attendance" }
                        )
                        "orders" -> OrdersScreen(
                            orders = orders,
                            clients = clients,
                            engineers = engineers,
                            services = services,
                            role = role,
                            initialFilter = orderFilter,
                            prefillClient = prefillClient,
                            onClearPrefillClient = { prefillClient = null },
                            observeHistory = { viewModel.observeOrderHistory(it) },
                            onCreateOrder = { viewModel.createOrder(it) },
                            onUpdateOrder = { viewModel.updateOrderDetails(it) },
                            onChangeStatus = { o, s, n -> viewModel.changeOrderStatus(o, s, n) },
                            onDeleteOrder = { viewModel.deleteOrder(it) },
                            onRecordPayment = { o, a, m, d, r, n -> viewModel.recordPayment(o, a, m, d, r, n) },
                            onSendManualSms = { n, p, oid, fn, t, m -> viewModel.sendSms(n, p, oid, fn, t, m) },
                            onAddService = { n, f -> viewModel.addServiceType(n, f) }
                        )
                        "clients" -> ClientsScreen(
                            clients = clients,
                            orders = orders,
                            services = services,
                            onSaveClient = { viewModel.saveClient(it) },
                            onDeleteClient = { viewModel.deleteClient(it) },
                            onCreateOrderForClient = { c ->
                                prefillClient = c
                                currentRoute = "orders"
                            }
                        )
                        "engineers" -> EngineersScreen(
                            engineers = engineers,
                            orders = orders,
                            onSaveEngineer = { viewModel.saveEngineer(it) },
                            onDeleteEngineer = { viewModel.deleteEngineer(it) }
                        )
                        "attendance" -> AttendanceScreen(
                            records = attendance,
                            engineers = engineers,
                            onSaveAttendance = { viewModel.saveAttendance(it) },
                            onDeleteAttendance = { viewModel.deleteAttendance(it) }
                        )
                        "daily_reports" -> DailyReportsScreen(
                            reports = dailyReports,
                            engineers = engineers,
                            orders = orders,
                            onSaveReport = { viewModel.saveDailyReport(it) },
                            onDeleteReport = { viewModel.deleteDailyReport(it) }
                        )
                        "accounting" -> AccountingScreen(
                            officeName = profile?.officeName ?: "دفتر مهندسی نقشه‌برداری",
                            metrics = metrics,
                            orders = orders,
                            payments = payments,
                            expenses = expenses,
                            onRecordPayment = { o, a, m, d, r, n -> viewModel.recordPayment(o, a, m, d, r, n) },
                            onDeletePayment = { viewModel.deletePayment(it) },
                            onSaveExpense = { viewModel.saveExpense(it) },
                            onDeleteExpense = { viewModel.deleteExpense(it) },
                            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                        "documents" -> DocumentsScreen(
                            documents = documents,
                            orders = orders,
                            onSaveDocument = { viewModel.saveDocument(it) },
                            onDeleteDocument = { viewModel.deleteDocument(it) }
                        )
                        "sms" -> SmsScreen(
                            profile = profile,
                            smsConfig = smsConfig,
                            smsLogs = smsLogs,
                            orders = orders,
                            onSendSms = { n, p, oid, fn, t, m -> viewModel.sendSms(n, p, oid, fn, t, m) },
                            onSaveSettings = { cfg, a1, a2, a3, a4, t1, t2, t3, t4 ->
                                viewModel.saveSmsSettings(cfg, a1, a2, a3, a4, t1, t2, t3, t4)
                            }
                        )
                        "more" -> MoreHubScreen(
                            role = role,
                            onOpenRoute = { currentRoute = it },
                            onSignOut = doSignOut
                        )
                        "settings" -> SettingsScreen(
                            profile = profile,
                            role = role,
                            services = services,
                            officeUsers = officeUsers,
                            auditLogs = auditLogs,
                            onSwitchRole = { viewModel.switchRole(it) },
                            onSaveProfile = { n, m, p, a -> viewModel.saveProfile(n, m, p, a) },
                            onAddService = { n, f -> viewModel.addServiceType(n, f) },
                            onDeleteService = { viewModel.deleteServiceType(it) },
                            onSaveOfficeUser = { viewModel.saveOfficeUser(it) },
                            onDeleteOfficeUser = { viewModel.deleteOfficeUser(it) },
                            onExportBackupJson = { viewModel.buildBackupJson() },
                            onRestoreBackupJson = { viewModel.restoreBackup(it) },
                            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onSignOut = doSignOut
                        )
                    }
                    if (isBusy) {
                        LinearProgressIndicator(
                            color = EmeraldBright,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
