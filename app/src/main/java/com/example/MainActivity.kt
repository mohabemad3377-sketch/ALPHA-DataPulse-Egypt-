package com.example

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.AppLanguage
import com.example.domain.BiText
import com.example.ui.MainViewModel
import com.example.ui.components.AlphaPlatformTopBar
import com.example.ui.screens.DocumentationVaultScreen
import com.example.ui.screens.HomeOverviewScreen
import com.example.ui.screens.HostingPlansScreen
import com.example.ui.screens.WebPortalScreen
import com.example.ui.theme.AlphaDataPulseTheme
import kotlinx.coroutines.launch

private enum class PortalDestination(
    val route: String,
    val label: BiText,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", BiText("الرئيسية", "Home"), Icons.Filled.Home, Icons.Outlined.Home),
    PLANS("plans", BiText("الاستضافة", "Hosting"), Icons.Filled.CloudQueue, Icons.Outlined.CloudQueue),
    VAULT("vault", BiText("التوثيق", "Vault"), Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser),
    PORTAL("portal", BiText("الموقع", "Web"), Icons.Filled.Language, Icons.Outlined.Language)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            AlphaDataPulseApp(viewModel = viewModel)
        }
    }
}

@Composable
fun AlphaDataPulseApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()

    val layoutDirection = if (uiState.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: PortalDestination.HOME.route
    val activity = LocalContext.current as? Activity

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.privacySettings.screenCaptureLock, activity) {
        val window = activity?.window
        if (window != null) {
            if (uiState.privacySettings.screenCaptureLock) {
                window.setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE
                )
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    LaunchedEffect(uiState.verificationBanner) {
        val msg = uiState.verificationBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AlphaDataPulseTheme(
        darkTheme = uiState.darkTheme,
        accentTheme = uiState.vipAccent
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 700.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        AlphaPlatformTopBar(
                            language = uiState.language,
                            darkTheme = uiState.darkTheme,
                            liveTime = uiState.liveTime,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onToggleTheme = viewModel::toggleTheme
                        )
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                PortalDestination.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label.get(uiState.language)
                                            )
                                        },
                                        label = { Text(dest.label.get(uiState.language)) },
                                        modifier = Modifier.testTag("nav_${dest.route}")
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
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                PortalDestination.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label.get(uiState.language)
                                            )
                                        },
                                        label = { Text(dest.label.get(uiState.language)) },
                                        modifier = Modifier.testTag("rail_${dest.route}")
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = PortalDestination.HOME.route,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(PortalDestination.HOME.route) {
                                HomeOverviewScreen(
                                    language = uiState.language,
                                    vipAccent = uiState.vipAccent,
                                    liveTime = uiState.liveTime,
                                    certificateCount = certificates.size,
                                    orderCount = orders.size,
                                    telemetryList = uiState.nodeTelemetry,
                                    isWhoisLoading = uiState.isWhoisLoading,
                                    whoisRecord = uiState.whoisRecord,
                                    onSelectVipAccent = viewModel::selectVipAccent,
                                    onRefreshProbe = viewModel::refreshTelemetryNow,
                                    onLookupDomain = viewModel::lookupDomain,
                                    onReserveDomain = { fqdn ->
                                        viewModel.reserveDomainAndOpenOrder(fqdn)
                                        navigateTo(PortalDestination.PLANS.route)
                                    },
                                    onSealWhoisProof = viewModel::sealWhoisCertificate,
                                    onSelectSegmentAndOpenPlans = { seg ->
                                        viewModel.selectSegment(seg)
                                        navigateTo(PortalDestination.PLANS.route)
                                    },
                                    onSelectLuxuryWebPlan = { plan ->
                                        viewModel.openOrderSheet(plan)
                                        navigateTo(PortalDestination.PLANS.route)
                                    },
                                    onOpenVault = { navigateTo(PortalDestination.VAULT.route) },
                                    onOpenWebPortal = { navigateTo(PortalDestination.PORTAL.route) }
                                )
                            }

                            composable(PortalDestination.PLANS.route) {
                                HostingPlansScreen(
                                    language = uiState.language,
                                    liveTime = uiState.liveTime,
                                    selectedSegment = uiState.selectedSegment,
                                    orders = orders,
                                    planForOrder = uiState.selectedPlanForOrder,
                                    prefilledDomain = uiState.prefilledDomainForOrder,
                                    redactPiiOnExport = uiState.privacySettings.redactPiiOnExport,
                                    onSelectSegment = viewModel::selectSegment,
                                    onOpenOrderSheet = { plan -> viewModel.openOrderSheet(plan) },
                                    onDismissOrderSheet = viewModel::dismissOrderSheet,
                                    onSubmitOrder = viewModel::submitHostingOrder,
                                    onDeleteOrder = viewModel::deleteOrder,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }

                            composable(PortalDestination.VAULT.route) {
                                DocumentationVaultScreen(
                                    language = uiState.language,
                                    liveTime = uiState.liveTime,
                                    certificates = certificates,
                                    enterpriseConfig = uiState.enterpriseConfig,
                                    isTestingWebhook = uiState.isTestingWebhook,
                                    webhookTestResult = uiState.webhookTestResult,
                                    privacySettings = uiState.privacySettings,
                                    isAuditingSecurity = uiState.isAuditingSecurity,
                                    securityAuditReport = uiState.securityAuditReport,
                                    onUpdatePrivacySettings = viewModel::updatePrivacySettings,
                                    onRunSecurityAudit = viewModel::runSecurityAudit,
                                    onSaveEnterpriseConfig = viewModel::saveEnterpriseConfig,
                                    onTestWebhook = viewModel::testEnterpriseWebhook,
                                    onCreateCertificate = viewModel::createTimestampCertificate,
                                    onDeleteCertificate = viewModel::deleteCertificate,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }

                            composable(PortalDestination.PORTAL.route) {
                                WebPortalScreen(
                                    language = uiState.language,
                                    vipAccent = uiState.vipAccent,
                                    liveTime = uiState.liveTime,
                                    enterpriseConfig = uiState.enterpriseConfig,
                                    privacySettings = uiState.privacySettings,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSelectVipAccent = viewModel::selectVipAccent,
                                    onSaveEnterpriseConfig = viewModel::saveEnterpriseConfig,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
