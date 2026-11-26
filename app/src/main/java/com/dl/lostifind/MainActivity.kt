package com.dl.lostifind

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.dl.lostifind.data.NotificationHelper
import com.dl.lostifind.data.Post
import com.dl.lostifind.ui.navigation.*
import com.dl.lostifind.ui.screens.*
import com.dl.lostifind.ui.theme.*
import com.dl.lostifind.viewmodel.AppViewModel
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createChannel(this)

        // osmdroid (OpenStreetMap) setup — free, no API key. Point its tile cache at
        // app-private storage so it doesn't need the WRITE_EXTERNAL_STORAGE permission,
        // and set a real user agent since OSM tile servers block the default one.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = getExternalFilesDir(null) ?: filesDir
            osmdroidTileCache = java.io.File(osmdroidBasePath, "tiles")
        }

        setContent {
            DLLostiTheme {
                DLLostiFindApp(vm)
            }
        }
    }
}

@Composable
fun DLLostiFindApp(vm: AppViewModel) {
    val currentUser by vm.currentUser.collectAsState()
    val toast       by vm.toast.collectAsState()

    var showSplash   by remember { mutableStateOf(true) }
    var adminLoggedIn by remember { mutableStateOf(false) }

    // Ask for notification permission (Android 13+) so match-found alerts can show.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op: if denied, notifications are simply skipped */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Splash
    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    // No login gate here — the app opens straight into the Browse feed, like a
    // storefront app. Login is only requested when it's actually needed (tapping
    // Profile, or submitting a report while signed out).

    // Main app
    val navController = rememberNavController()
    val navBackStack  by navController.currentBackStackEntryAsState()
    val currentRoute  = navBackStack?.destination?.route

    val hideBottomBar = currentRoute == Screen.Auth.route

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                if (!hideBottomBar) NavigationBar(
                    containerColor = White,
                    tonalElevation = 8.dp
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentRoute == item.route ||
                            (item.route == Screen.Feed.route && currentRoute == Screen.Detail.route)
                        val label = stringResource(item.labelRes)

                        NavigationBarItem(
                            selected = selected,
                            onClick  = {
                                if (item.route == Screen.Profile.route && currentUser == null) {
                                    // Not signed in yet — ask the user to log in first,
                                    // then land them on their Profile once they do.
                                    navController.navigate(Screen.Auth.route)
                                } else {
                                    // Reaching Report via the bottom bar is always a fresh
                                    // report, never a lingering edit from a previous visit.
                                    if (item.route == Screen.Report.route) vm.clearEdit()
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState    = true
                                    }
                                }
                            },
                            icon = {
                                Icon(item.icon, contentDescription = label,
                                    modifier = Modifier.size(22.dp))
                            },
                            label = {
                                Text(label, fontSize = 10.sp)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor   = Green700,
                                selectedTextColor   = Green700,
                                indicatorColor      = Green100,
                                unselectedIconColor = Gray300,
                                unselectedTextColor = Gray300
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController    = navController,
                startDestination = Screen.Feed.route,
                modifier         = Modifier.padding(innerPadding)
            ) {
                // Feed / Browse
                composable(Screen.Feed.route) {
                    FeedScreen(vm) { post ->
                        vm.selectPost(post)
                        navController.navigate(Screen.Detail.route)
                    }
                }

                // Detail
                composable(Screen.Detail.route) {
                    DetailScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onRequireLogin = { navController.navigate(Screen.Auth.route) },
                        onEditPost = { navController.navigate(Screen.Report.route) }
                    )
                }

                // Map
                composable(Screen.Map.route) {
                    MapScreen(vm) { post ->
                        vm.selectPost(post)
                        navController.navigate(Screen.Detail.route)
                    }
                }

                // Report — browsable without login, but submitting requires an account.
                // Doubles as the Edit Report form when vm.editingPost is set.
                composable(Screen.Report.route) {
                    ReportScreen(
                        vm = vm,
                        onSuccess = { isEdit ->
                            if (isEdit) {
                                // Editing was launched from a Detail screen still on the
                                // back stack — just return to it with the updated post.
                                navController.popBackStack()
                            } else {
                                navController.navigate(Screen.Feed.route) {
                                    popUpTo(Screen.Feed.route) { inclusive = true }
                                }
                            }
                        },
                        onRequireLogin = {
                            navController.navigate(Screen.Auth.route)
                        },
                        onCancelEdit = {
                            navController.popBackStack()
                        }
                    )
                }

                // Profile
                composable(Screen.Profile.route) {
                    if (currentUser == null) {
                        // Reached directly (e.g. after logging out) without a session —
                        // send the user to sign in instead of showing a blank screen.
                        AuthScreen(
                            vm = vm,
                            onClose = { navController.popBackStack() },
                            onAuthSuccess = {
                                navController.navigate(Screen.Profile.route) {
                                    popUpTo(Screen.Profile.route) { inclusive = true }
                                }
                            },
                            onAdminSuccess = {
                                adminLoggedIn = true
                                navController.navigate(Screen.Admin.route) {
                                    popUpTo(Screen.Profile.route) { inclusive = true }
                                }
                            }
                        )
                    } else {
                        ProfileScreen(
                            vm = vm,
                            onNavigateToFeed = { navController.navigate(Screen.Report.route) },
                            onPostClick = { p ->
                                vm.selectPost(p)
                                navController.navigate(Screen.Detail.route)
                            }
                        )
                    }
                }

                // Auth — shown on demand (tapping Profile while signed out, or trying
                // to submit a report while signed out). Admin credentials entered here
                // open the Admin Dashboard instead of a normal user Profile.
                composable(Screen.Auth.route) {
                    AuthScreen(
                        vm = vm,
                        onClose = { navController.popBackStack() },
                        onAuthSuccess = {
                            navController.navigate(Screen.Profile.route) {
                                popUpTo(Screen.Auth.route) { inclusive = true }
                            }
                        },
                        onAdminSuccess = {
                            adminLoggedIn = true
                            navController.navigate(Screen.Admin.route) {
                                popUpTo(Screen.Auth.route) { inclusive = true }
                            }
                        }
                    )
                }

                // Admin dashboard
                composable(Screen.Admin.route) {
                    if (adminLoggedIn) {
                        AdminDashboardScreen(vm) {
                            adminLoggedIn = false
                            navController.popBackStack()
                        }
                    } else {
                        // No active admin session — send back to sign in.
                        AuthScreen(
                            vm = vm,
                            onClose = { navController.popBackStack() },
                            onAuthSuccess = {
                                navController.navigate(Screen.Profile.route) {
                                    popUpTo(Screen.Admin.route) { inclusive = true }
                                }
                            },
                            onAdminSuccess = {
                                adminLoggedIn = true
                                navController.navigate(Screen.Admin.route) {
                                    popUpTo(Screen.Admin.route) { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }

        // ── Toast overlay ─────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = toast.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
            enter = slideInVertically() + fadeIn(),
            exit  = slideOutVertically() + fadeOut()
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .then(
                        if (toast.startsWith("⚠") || toast.contains("removed", true))
                            Modifier
                        else Modifier
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (toast.startsWith("⚠")) Coral600 else Green700,
                    shadowElevation = 8.dp
                ) {
                    Text(
                        toast,
                        modifier    = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        color       = White,
                        fontSize    = 13.sp,
                        fontWeight  = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
