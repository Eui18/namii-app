package com.namii.app.core.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.namii.app.core.notifications.domain.model.PendingNotificationAction
import com.namii.app.core.permissions.isPermissionPermanentlyDenied
import com.namii.app.core.permissions.markPermissionsRequested
import com.namii.app.core.permissions.openAppSettings
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.presentation.components.ClientAuthBottomSheets
import com.namii.app.features.auth.presentation.viewmodels.AuthModalViewModel
import com.namii.app.features.auth.presentation.viewmodels.PendingAuthAction
import com.namii.app.ui.theme.CacaoDark
import com.namii.app.ui.theme.DuraznoClear
import com.namii.app.ui.theme.PureWhite
import kotlinx.coroutines.launch

@Composable
fun MainAppScreen(
    mainAppViewModel: MainAppViewModel = hiltViewModel(),
    authModalViewModel: AuthModalViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val authSheetState by authModalViewModel.uiState.collectAsStateWithLifecycle()
    val pendingRating by mainAppViewModel.pendingRating.collectAsStateWithLifecycle()
    val isOnline by mainAppViewModel.isOnline.collectAsStateWithLifecycle()
    val currentSession by mainAppViewModel.currentSession.collectAsStateWithLifecycle()
    val notificationAction by mainAppViewModel.pendingNotificationAction.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val showSettingsSnackbar: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Ajustes",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                context.openAppSettings()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (context.isPermissionPermanentlyDenied(Manifest.permission.POST_NOTIFICATIONS)) {
                showSettingsSnackbar("Activa las notificaciones en Ajustes para recibir avisos de clientes.")
            } else {
                showMessage("Notificaciones desactivadas. Puedes activarlas después desde Ajustes.")
            }
        }
    }

    var promptedNotificationForSellerId by rememberSaveable { mutableStateOf<Int?>(null) }

    val sellerId = currentSession?.takeIf { it.user.role == UserRole.VENDEDOR }?.user?.id
    val isAuthenticatedSellerScreen = currentRoute != null &&
        currentRoute.startsWith("seller/") &&
        currentRoute != SellerRoutes.LOGIN &&
        currentRoute != SellerRoutes.REGISTER &&
        currentRoute != SellerRoutes.ENTRY

    LaunchedEffect(sellerId, isAuthenticatedSellerScreen) {
        if (sellerId == null) {
            promptedNotificationForSellerId = null
            return@LaunchedEffect
        }
        if (!isAuthenticatedSellerScreen || promptedNotificationForSellerId == sellerId) {
            return@LaunchedEffect
        }
        promptedNotificationForSellerId = sellerId

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                if (context.isPermissionPermanentlyDenied(Manifest.permission.POST_NOTIFICATIONS)) {
                    showSettingsSnackbar("Las notificaciones están bloqueadas. Puedes habilitarlas en Ajustes.")
                } else {
                    context.markPermissionsRequested(Manifest.permission.POST_NOTIFICATIONS)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    LaunchedEffect(notificationAction) {
        when (notificationAction) {
            is PendingNotificationAction.NavigateToSellerMessages -> {
                val route = navController.currentBackStackEntry?.destination?.route
                if (route != SellerRoutes.MESSAGES) {
                    if (route != SellerRoutes.DASHBOARD) {
                        val outsideSellerMain = route == null ||
                            !route.startsWith("seller/") ||
                            route == SellerRoutes.LOGIN ||
                            route == SellerRoutes.REGISTER ||
                            route == SellerRoutes.ENTRY
                        navController.navigate(SellerRoutes.DASHBOARD) {
                            if (outsideSellerMain) {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                            launchSingleTop = true
                        }
                    }
                    navController.navigate(SellerRoutes.MESSAGES) {
                        launchSingleTop = true
                    }
                }
                mainAppViewModel.consumePendingNotification()
            }
            PendingNotificationAction.RequireSellerLogin -> {
                // Se conserva el destino pendiente para navegar tras autenticarse como VENDEDOR.
                val route = navController.currentBackStackEntry?.destination?.route
                if (route != SellerRoutes.LOGIN && route != SellerRoutes.REGISTER) {
                    navController.navigate(AppRoutes.WELCOME_ROLE) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                    navController.navigate(SellerRoutes.LOGIN)
                }
            }
            PendingNotificationAction.Discard -> {
                mainAppViewModel.consumePendingNotification()
            }
            PendingNotificationAction.None -> Unit
        }
    }

    LaunchedEffect(Unit) {
        mainAppViewModel.sessionExpired.collect {
            showMessage("Tu sesión expiró. Inicia sesión de nuevo.")
            val route = navController.currentBackStackEntry?.destination?.route
            if (route != null && route.startsWith("seller/")) {
                navController.navigate(AppRoutes.WELCOME_ROLE) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
                navController.navigate(SellerRoutes.LOGIN)
            }
        }
    }

    val showBottomBar = currentRoute == ClientRoutes.HOME ||
        currentRoute == ClientRoutes.CATEGORY_LIST ||
        currentRoute == ClientRoutes.POPULAR ||
        currentRoute == ClientRoutes.SEARCH ||
        currentRoute == ClientRoutes.MAP_PATTERN ||
        currentRoute == ClientRoutes.FAVORITES

    val startDestination = remember {
        if (mainAppViewModel.isSellerLoggedIn) {
            SellerRoutes.ENTRY
        } else {
            AppRoutes.WELCOME_ROLE
        }
    }

    Scaffold(
        containerColor = PureWhite,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                AppBottomNavigationBar(
                    navController = navController,
                    currentRoute = currentRoute
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isOnline) {
                Surface(
                    color = DuraznoClear,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sin conexión. Mostrando los datos guardados.",
                        color = CacaoDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }
            }

            AppNavHost(
                navController = navController,
                startDestination = startDestination,
                isSellerLoggedIn = { mainAppViewModel.isSellerLoggedIn },
                pendingRating = pendingRating,
                onConsumedPendingRating = mainAppViewModel::consumePendingRating,
                onOpenLogin = {
                    authModalViewModel.openLogin(
                        contextMessage = "Inicia sesión en tu cuenta",
                        pendingAction = PendingAuthAction.OpenFavorites
                    )
                },
                onOpenRegister = {
                    authModalViewModel.openRegister(
                        contextMessage = "Crea tu cuenta de cliente",
                        pendingAction = PendingAuthAction.OpenFavorites
                    )
                },
                onRequireAuthForFavorite = { est ->
                    authModalViewModel.openLogin(
                        contextMessage = "Inicia sesión para guardar ${est.name}",
                        pendingAction = PendingAuthAction.ToggleFavorite(est.id, est.name)
                    )
                },
                onRequireAuthForRating = { est, stars ->
                    authModalViewModel.openLogin(
                        contextMessage = "Inicia sesión para calificar ${est.name}",
                        pendingAction = PendingAuthAction.RateEstablishment(est.id, est.name, stars)
                    )
                },
                onShowMessage = showMessage,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }

    ClientAuthBottomSheets(
        state = authSheetState,
        onDismiss = authModalViewModel::dismiss,
        onSwitchMode = authModalViewModel::switchMode,
        onNameChanged = authModalViewModel::onNameChanged,
        onEmailChanged = authModalViewModel::onEmailChanged,
        onPasswordChanged = authModalViewModel::onPasswordChanged,
        onConfirmPasswordChanged = authModalViewModel::onConfirmPasswordChanged,
        onSubmitLogin = {
            authModalViewModel.submitLogin { completedAction ->
                mainAppViewModel.handleAuthCompleted(completedAction, showMessage)
            }
        },
        onSubmitRegister = {
            authModalViewModel.submitRegister { completedAction ->
                mainAppViewModel.handleAuthCompleted(completedAction, showMessage)
            }
        }
    )
}
