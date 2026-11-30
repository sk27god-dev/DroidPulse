package com.example

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.domain.model.AuthUser
import com.example.domain.repository.UserPreferences
import com.example.presentation.common.ConcentricCoreRingsGauge
import com.example.presentation.common.CpuArcGauge
import com.example.presentation.common.GuardianShieldMascot
import com.example.presentation.common.MiniSparkline
import com.example.presentation.common.RamAllocationDonut
import com.example.presentation.common.SegmentedMemoryBar
import com.example.presentation.common.TelemetryLineChart
import com.example.ui.theme.DroidPulseTheme
import com.example.ui.theme.LocalTelemetryColors
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppLaunchRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun launchApp_unauthenticatedShowsGoogleSignInGate() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("auth_screen").assertExists()
    composeTestRule.onNodeWithTag("auth_google_sign_in_button").assertExists()
  }

  @Test
  fun authenticatedScaffold_exerciseAllFiveTabs_cloudHub_settingsAndAudit() {
    val testUser = AuthUser(
      uid = "test_uid_robolectric",
      displayName = "Test Engineer",
      email = "engineer@example.com",
      photoUrl = null,
    )

    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        var prefs by remember { mutableStateOf(UserPreferences()) }
        DroidPulseTheme(
          darkTheme = prefs.darkThemeEnabled,
          useDynamicColor = prefs.dynamicColorEnabled,
        ) {
          DroidPulseRootContent(
            currentUser = testUser,
            widthSizeClass = WindowWidthSizeClass.Compact,
            preferences = prefs,
            onUserSessionActive = { },
            onToggleDarkTheme = { prefs = prefs.copy(darkThemeEnabled = it) },
            onToggleDynamicColor = { prefs = prefs.copy(dynamicColorEnabled = it) },
            onToggleBackgroundMonitor = { prefs = prefs.copy(backgroundMonitorEnabled = it) },
            onToggleDataSaver = { prefs = prefs.copy(dataSaverEnabled = it) },
            onSignOut = { },
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_home").assertExists()
    composeTestRule.onNodeWithTag("nav_status").assertExists()
    composeTestRule.onNodeWithTag("nav_memory").assertExists()
    composeTestRule.onNodeWithTag("nav_network").assertExists()
    composeTestRule.onNodeWithTag("nav_processes").assertExists()

    Thread.sleep(400)
    composeTestRule.waitForIdle()

    // Home -> Open Cloud Sync & Live Config Hub
    composeTestRule.onNodeWithTag("home_list")
      .performScrollToNode(hasTestTag("home_cloud_hub_card"))
    composeTestRule.onNodeWithTag("home_cloud_hub_card").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cloud_hub_list").assertExists()
    composeTestRule.onNodeWithTag("cloud_sync_now_button").assertExists()
    composeTestRule.onNodeWithTag("cloud_hub_list")
      .performScrollToNode(hasTestTag("cloud_refresh_config_button"))
    composeTestRule.onNodeWithTag("cloud_refresh_config_button").assertExists()
    composeTestRule.onNodeWithTag("cloud_hub_list")
      .performScrollToNode(hasTestTag("cloud_tab_audits"))
    composeTestRule.onNodeWithTag("cloud_tab_audits").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cloud_tab_security").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cloud_tab_telemetry").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cloud_hub_list")
      .performScrollToNode(hasTestTag("cloud_back_button"))
    composeTestRule.onNodeWithTag("cloud_back_button").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Status -> capture sample
    composeTestRule.onNodeWithTag("nav_status").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("status_list")
      .performScrollToNode(hasTestTag("record_snapshot_button"))
    composeTestRule.onNodeWithTag("record_snapshot_button").performClick()
    Thread.sleep(250)
    composeTestRule.waitForIdle()

    // Navigate to Memory
    composeTestRule.onNodeWithTag("nav_memory").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("memory_list")
      .performScrollToNode(hasTestTag("memory_sweep_button"))
    composeTestRule.onNodeWithTag("memory_sweep_button").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Network
    composeTestRule.onNodeWithTag("nav_network").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("network_list")
      .performScrollToNode(hasTestTag("network_data_saver_switch"))
    composeTestRule.onNodeWithTag("network_data_saver_switch").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Processes
    composeTestRule.onNodeWithTag("nav_processes").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("process_filter_all").performClick()
    composeTestRule.waitForIdle()

    // Open Threat Details via Top Bar Bell
    composeTestRule.onNodeWithTag("topbar_alerts_button").performClick()
    composeTestRule.waitForIdle()
    Thread.sleep(300)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("security_list")
      .performScrollToNode(hasTestTag("security_mode_permissions"))
    composeTestRule.onNodeWithTag("security_mode_permissions").performClick()
    composeTestRule.waitForIdle()

    // Open Settings Bottom Sheet -> toggle switches & open Permission Audit
    composeTestRule.onNodeWithTag("topbar_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_cloud_hub_button").assertExists()
    composeTestRule.onNodeWithTag("settings_sign_out_button").assertExists()
    composeTestRule.onNodeWithTag("settings_dark_mode_switch")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_dark_mode_switch").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_permission_audit_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    Thread.sleep(300)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("permission_audit_list").assertExists()
  }

  @Test
  fun edgeCaseBotanicalWidgets_renderWithoutCrash() {
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        DroidPulseTheme(darkTheme = false, useDynamicColor = false) {
          val colors = LocalTelemetryColors.current
          Column {
            ConcentricCoreRingsGauge(
              outerFraction = Float.NaN,
              middleFraction = -1f,
              innerFraction = 5f,
              centerValue = "2.84",
              centerUnit = "GHz",
              centerCaption = "Peak",
            )
            RamAllocationDonut(
              systemFraction = Float.NaN,
              userFraction = 0.5f,
              cachedFraction = 0.8f,
              activeGbText = "7.4 GB",
              subtitleText = "0 packages",
            )
            MiniSparkline(points = listOf(Float.NaN), lineColor = colors.emerald)
            GuardianShieldMascot(isClean = true)
            CpuArcGauge(cpuPercent = Float.NaN, subtitle = "NAN GUARD")
            FlowRow {
              repeat(4) { idx ->
                Text("C$idx: 1800 MHz")
              }
            }
            SegmentedMemoryBar(
              usedBytes = 12_000_000_000L,
              cachedBytes = 8_000_000_000L,
              totalBytes = 8_000_000_000L,
            )
            SegmentedMemoryBar(
              usedBytes = 0L,
              cachedBytes = 0L,
              totalBytes = 0L,
            )
            TelemetryLineChart(
              seriesList = listOf(listOf(10f, Float.NaN, 30f), emptyList()),
              seriesColors = listOf(colors.emerald, colors.cobalt),
            )
          }
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("NAN GUARD").assertExists()
    composeTestRule.onNodeWithText("C0: 1800 MHz").assertExists()
  }
}
