package com.example.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.domain.model.AuthUser
import com.example.presentation.common.BotanicalCard
import com.example.presentation.common.BotanicalGradientHeroCard
import com.example.presentation.common.BotanicalInnerTile
import com.example.presentation.common.StatusPillBadge
import com.example.presentation.common.TactileButtonTone
import com.example.presentation.common.TactilePillButton
import com.example.ui.theme.LocalTelemetryColors

@Composable
fun AuthScreen(
  onAuthSuccess: (AuthUser) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val colors = LocalTelemetryColors.current
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isCheckingAutoSignIn by rememberSaveable { mutableStateOf(true) }
  var isSigningIn by rememberSaveable { mutableStateOf(false) }
  var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = { user ->
        isCheckingAutoSignIn = false
        onAuthSuccess(user)
      },
      onUnauthenticated = {
        isCheckingAutoSignIn = false
      },
      scope = scope,
    )
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("auth_screen"),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 560.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Hero welcome card in Botanical Sage
        BotanicalGradientHeroCard {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(colors.primaryFixed),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = stringResource(R.string.auth_shield_cd),
                tint = colors.onPrimaryFixed,
                modifier = Modifier.size(32.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.auth_eyebrow),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          Text(
            text = stringResource(R.string.auth_headline),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.auth_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(14.dp))

          StatusPillBadge(
            text = "Firebase Auth · Firestore · Remote Config",
            containerColor = colors.innerTileSurface,
            contentColor = MaterialTheme.colorScheme.primary,
            showDot = true,
          )
        }

        // Value highlights card
        BotanicalCard(cornerRadius = 26.dp, contentPadding = 16.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AuthFeatureRow(
              icon = Icons.Filled.CloudSync,
              iconBg = colors.primaryFixed.copy(alpha = 0.6f),
              iconTint = MaterialTheme.colorScheme.primary,
              title = stringResource(R.string.auth_feature_sync_title),
              body = stringResource(R.string.auth_feature_sync_body),
            )
            AuthFeatureRow(
              icon = Icons.Filled.Tune,
              iconBg = colors.secondaryFixed,
              iconTint = colors.cobalt,
              title = stringResource(R.string.auth_feature_config_title),
              body = stringResource(R.string.auth_feature_config_body),
            )
            AuthFeatureRow(
              icon = Icons.Filled.Lock,
              iconBg = colors.tertiaryFixed,
              iconTint = colors.ochre,
              title = stringResource(R.string.auth_feature_privacy_title),
              body = stringResource(R.string.auth_feature_privacy_body),
            )
          }
        }

        // Dismissible error card
        errorMessage?.let { message ->
          BotanicalCard(
            cornerRadius = 20.dp,
            contentPadding = 14.dp,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.testTag("auth_error_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = { errorMessage = null },
                modifier = Modifier.testTag("auth_dismiss_error_button"),
              ) {
                Text(
                  text = stringResource(R.string.auth_dismiss_error),
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }
        }

        // Sign-In action card
        BotanicalCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
          if (isCheckingAutoSignIn || isSigningIn) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = if (isSigningIn) {
                  stringResource(R.string.auth_signing_in)
                } else {
                  stringResource(R.string.auth_checking_session)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          TactilePillButton(
            text = stringResource(R.string.auth_cta_google),
            icon = Icons.AutoMirrored.Filled.Login,
            tone = TactileButtonTone.PRIMARY,
            enabled = !isSigningIn,
            onClick = {
              errorMessage = null
              isSigningIn = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { user ->
                  isSigningIn = false
                  onAuthSuccess(user)
                },
                onAuthError = { err ->
                  isSigningIn = false
                  errorMessage = err
                },
                onAuthCancelled = {
                  isSigningIn = false
                },
                scope = scope,
              )
            },
            modifier = Modifier.testTag("auth_google_sign_in_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  title: String,
  body: String,
) {
  BotanicalInnerTile(cornerRadius = 18.dp, contentPadding = 12.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
