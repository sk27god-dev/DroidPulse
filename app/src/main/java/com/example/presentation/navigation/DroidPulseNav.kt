package com.example.presentation.navigation

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.domain.model.AuthUser
import com.example.domain.repository.UserPreferences
import com.example.presentation.audit.PermissionAuditScreen
import com.example.presentation.cloud.CloudHubScreen
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.memory.MemoryScreen
import com.example.presentation.network.NetworkScreen
import com.example.presentation.processes.ProcessInspectorScreen
import com.example.presentation.processes.ProcessesScreen
import com.example.presentation.security.SecurityScreen
import com.example.presentation.status.StatusScreen
import com.example.ui.theme.LocalTelemetryColors
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object StatusRoute

@Serializable
data object MemoryRoute

@Serializable
data object NetworkRoute

@Serializable
data object ProcessesRoute

@Serializable
data class ProcessInspectorRoute(val packageName: String)

@Serializable
data object ThreatDetailsRoute

@Serializable
data object PermissionAuditRoute

@Serializable
data object CloudHubRoute

private data class TopLevelDestination(
  val route: Any,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val matches: (NavDestination?) -> Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DroidPulseAppScaffold(
  widthSizeClass: androidx.compose.material3.windowsizeclass.WindowWidthSizeClass,
  currentUser: AuthUser,
  preferences: UserPreferences,
  onToggleDarkTheme: (Boolean) -> Unit,
  onToggleDynamicColor: (Boolean) -> Unit,
  onToggleBackgroundMonitor: (Boolean) -> Unit,
  onToggleDataSaver: (Boolean) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination
  val colors = LocalTelemetryColors.current
  val context = LocalContext.current

  var showSettingsSheet by rememberSaveable { mutableStateOf(false) }

  val destinations = listOf(
    TopLevelDestination(
      route = HomeRoute,
      labelRes = R.string.nav_home,
      selectedIcon = Icons.Filled.Home,
      unselectedIcon = Icons.Outlined.Home,
      testTag = "nav_home",
      matches = { dest -> dest?.hierarchy?.any { it.hasRoute<HomeRoute>() } == true },
    ),
    TopLevelDestination(
      route = StatusRoute,
      labelRes = R.string.nav_status,
      selectedIcon = Icons.Filled.Speed,
      unselectedIcon = Icons.Outlined.Speed,
      testTag = "nav_status",
      matches = { dest -> dest?.hierarchy?.any { it.hasRoute<StatusRoute>() } == true },
    ),
    TopLevelDestination(
      route = MemoryRoute,
      labelRes = R.string.nav_memory,
      selectedIcon = Icons.Filled.Memory,
      unselectedIcon = Icons.Outlined.Memory,
      testTag = "nav_memory",
      matches = { dest -> dest?.hierarchy?.any { it.hasRoute<MemoryRoute>() } == true },
    ),
    TopLevelDestination(
      route = NetworkRoute,
      labelRes = R.string.nav_network,
      selectedIcon = Icons.Filled.Wifi,
      unselectedIcon = Icons.Outlined.Wifi,
      testTag = "nav_network",
      matches = { dest -> dest?.hierarchy?.any { it.hasRoute<NetworkRoute>() } == true },
    ),
    TopLevelDestination(
      route = ProcessesRoute,
      labelRes = R.string.nav_processes,
      selectedIcon = Icons.Filled.ListAlt,
      unselectedIcon = Icons.Outlined.ListAlt,
      testTag = "nav_processes",
      matches = { dest ->
        dest?.hierarchy?.any {
          it.hasRoute<ProcessesRoute>() || it.hasRoute<ProcessInspectorRoute>()
        } == true
      },
    ),
  )

  fun navigateTopLevel(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun openSecurityAlerts() {
    navController.navigate(ThreatDetailsRoute) {
      launchSingleTop = true
    }
  }

  fun openProcessInspector(packageName: String) {
    navController.navigate(ProcessInspectorRoute(packageName = packageName)) {
      launchSingleTop = true
    }
  }

  fun openPermissionAudit() {
    navController.navigate(PermissionAuditRoute) {
      launchSingleTop = true
    }
  }

  fun openCloudHub() {
    navController.navigate(CloudHubRoute) {
      launchSingleTop = true
    }
  }

  val activeSubtitle = when {
    currentDestination?.hasRoute<StatusRoute>() == true -> "Status"
    currentDestination?.hasRoute<MemoryRoute>() == true -> "Memory"
    currentDestination?.hasRoute<NetworkRoute>() == true -> "Network"
    currentDestination?.hasRoute<ProcessesRoute>() == true -> "Processes"
    currentDestination?.hasRoute<ProcessInspectorRoute>() == true -> "Process Inspector"
    currentDestination?.hasRoute<ThreatDetailsRoute>() == true -> "Threat Details"
    currentDestination?.hasRoute<PermissionAuditRoute>() == true -> "Permission Audit"
    currentDestination?.hasRoute<CloudHubRoute>() == true -> "Cloud & Config"
    else -> "Home"
  }

  val useNavRail = widthSizeClass != androidx.compose.material3.windowsizeclass.WindowWidthSizeClass.Compact

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      DroidPulseTopBar(
        subtitle = activeSubtitle,
        onSearchClick = { navigateTopLevel(ProcessesRoute) },
        onAlertsClick = { openSecurityAlerts() },
        onSettingsClick = { showSettingsSheet = true },
      )
    },
    bottomBar = {
      if (!useNavRail) {
        NavigationBar(
          containerColor = colors.cardSurface,
          tonalElevation = 0.dp,
        ) {
          destinations.forEach { dest ->
            val selected = dest.matches(currentDestination)
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
              selected = selected,
              onClick = { navigateTopLevel(dest.route) },
              icon = {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = label,
                )
              },
              label = {
                Text(
                  text = label,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = colors.onPrimaryFixed,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = colors.primaryFixed,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
              modifier = Modifier.testTag(dest.testTag),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (useNavRail) {
        NavigationRail(
          containerColor = colors.cardSurface,
        ) {
          destinations.forEach { dest ->
            val selected = dest.matches(currentDestination)
            val label = stringResource(dest.labelRes)
            NavigationRailItem(
              selected = selected,
              onClick = { navigateTopLevel(dest.route) },
              icon = {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = label,
                )
              },
              label = { Text(label) },
              colors = NavigationRailItemDefaults.colors(
                selectedIconColor = colors.onPrimaryFixed,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = colors.primaryFixed,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
              modifier = Modifier.testTag(dest.testTag),
            )
          }
        }
      }

      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
      ) {
        NavHost(
          navController = navController,
          startDestination = HomeRoute,
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        ) {
          composable<HomeRoute> {
            DashboardScreen(
              onNavigateToStatus = { navigateTopLevel(StatusRoute) },
              onNavigateToMemory = { navigateTopLevel(MemoryRoute) },
              onNavigateToNetwork = { navigateTopLevel(NetworkRoute) },
              onNavigateToProcesses = { navigateTopLevel(ProcessesRoute) },
              onNavigateToSecurity = { openSecurityAlerts() },
              onNavigateToPermissionAudit = { openPermissionAudit() },
              onNavigateToCloudHub = { openCloudHub() },
              onOpenProcessInspector = { pkg -> openProcessInspector(pkg) },
            )
          }
          composable<StatusRoute> {
            StatusScreen(
              onNavigateToSecurity = { openSecurityAlerts() },
            )
          }
          composable<MemoryRoute> {
            MemoryScreen(
              onViewAllProcesses = { navigateTopLevel(ProcessesRoute) },
              onOpenProcessInspector = { pkg -> openProcessInspector(pkg) },
            )
          }
          composable<NetworkRoute> {
            NetworkScreen()
          }
          composable<ProcessesRoute> {
            ProcessesScreen(
              onInspectProcess = { pkg -> openProcessInspector(pkg) },
            )
          }
          composable<ProcessInspectorRoute> { entry ->
            val route = entry.toRoute<ProcessInspectorRoute>()
            ProcessInspectorScreen(
              packageName = route.packageName,
              onNavigateBack = { navController.popBackStack() },
            )
          }
          composable<ThreatDetailsRoute> {
            SecurityScreen(
              onNavigateBack = { navController.popBackStack() },
              onNavigateToPermissionAudit = { openPermissionAudit() },
            )
          }
          composable<PermissionAuditRoute> {
            PermissionAuditScreen(
              onNavigateBack = { navController.popBackStack() },
              onInspectPackage = { pkg -> openProcessInspector(pkg) },
            )
          }
          composable<CloudHubRoute> {
            CloudHubScreen(
              currentUser = currentUser,
              onNavigateBack = { navController.popBackStack() },
              onSignOut = onSignOut,
            )
          }
        }
      }
    }
  }

  if (showSettingsSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showSettingsSheet = false },
      sheetState = sheetState,
      containerColor = colors.cardSurface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "DroidPulse Settings",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Customize theme appearance, live telemetry service, and cloud sync.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Signed-in Google Account Card
        BotanicalInnerTile(cornerRadius = 18.dp, contentPadding = 14.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentUser.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (!currentUser.email.isNullOrBlank()) {
                Text(
                  text = currentUser.email,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                showSettingsSheet = false
                openCloudHub()
              },
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("settings_cloud_hub_button"),
            ) {
              Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Cloud & Config", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = {
                showSettingsSheet = false
                onSignOut()
              },
              modifier = Modifier
                .weight(0.8f)
                .minimumInteractiveComponentSize()
                .testTag("settings_sign_out_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sign Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }

        SettingToggleRow(
          title = "Botanical Dark Mode",
          subtitle = "Switch between Sage Light and Forest Dark",
          checked = preferences.darkThemeEnabled,
          onCheckedChange = onToggleDarkTheme,
          testTag = "settings_dark_mode_switch",
        )

        SettingToggleRow(
          title = "Material 3 Dynamic Color",
          subtitle = "Use Android 12+ wallpaper palette accents",
          checked = preferences.dynamicColorEnabled,
          onCheckedChange = onToggleDynamicColor,
          testTag = "dynamic_color_switch",
        )

        SettingToggleRow(
          title = "Background Telemetry Monitor",
          subtitle = "Persistent notification & history samples",
          checked = preferences.backgroundMonitorEnabled,
          onCheckedChange = onToggleBackgroundMonitor,
          testTag = "settings_bg_monitor_switch",
        )

        SettingToggleRow(
          title = "Data Saver Polling",
          subtitle = "Throttle telemetry refresh per Remote Config policy",
          checked = preferences.dataSaverEnabled,
          onCheckedChange = onToggleDataSaver,
          testTag = "settings_data_saver_switch",
        )

        HorizontalDivider(color = colors.cardBorder)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              showSettingsSheet = false
              openPermissionAudit()
            },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("settings_permission_audit_button"),
          ) {
            Text("Permission Audit")
          }
          OutlinedButton(
            onClick = {
              val intent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
              )
              runCatching { context.startActivity(intent) }
                .onFailure {
                  runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                }
            },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize(),
          ) {
            Text("Battery Settings")
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun DroidPulseTopBar(
  subtitle: String,
  onSearchClick: () -> Unit,
  onAlertsClick: () -> Unit,
  onSettingsClick: () -> Unit,
) {
  val colors = LocalTelemetryColors.current
  Surface(
    color = MaterialTheme.colorScheme.background,
    shadowElevation = 0.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(colors.primaryFixed),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = "DroidPulse emblem",
            tint = colors.onPrimaryFixed,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        IconButton(
          onClick = onSearchClick,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("topbar_search_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search processes",
            tint = MaterialTheme.colorScheme.onBackground,
          )
        }

        IconButton(
          onClick = onAlertsClick,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("topbar_alerts_button"),
        ) {
          Box {
            Icon(
              imageVector = Icons.Outlined.Notifications,
              contentDescription = "Security alerts",
              tint = MaterialTheme.colorScheme.onBackground,
            )
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error)
                .align(Alignment.TopEnd),
            )
          }
        }

        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onSettingsClick)
            .testTag("topbar_settings_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = "Open DroidPulse settings",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  BotanicalInnerTile(cornerRadius = 18.dp, contentPadding = 14.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.testTag(testTag),
      )
    }
  }
}
