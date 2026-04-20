package com.emergent.stryker.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.emergent.stryker.data.repository.ServiceLocator
import com.emergent.stryker.utils.BiometricOutcome
import com.emergent.stryker.utils.Biometrics
import kotlinx.coroutines.launch

/**
 * Blocks its [content] behind a biometric prompt when the
 * `biometric_history` preference is enabled. When disabled or unavailable
 * (e.g. no enrolled fingerprint), content is shown directly.
 */
@Composable
fun BiometricGate(
    title: String = "Unlock history",
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val enabled by ServiceLocator.settings.biometricHistoryFlow
        .collectAsState(initial = false)
    var unlocked by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(enabled, activity) {
        if (!enabled) { unlocked = true; return@LaunchedEffect }
        if (activity == null) { unlocked = true; return@LaunchedEffect }
        if (!Biometrics.canAuthenticate(context)) {
            // No enrollment → don't block, fall through.
            unlocked = true; return@LaunchedEffect
        }
        when (val res = Biometrics.authenticate(activity, title)) {
            BiometricOutcome.Success -> unlocked = true
            BiometricOutcome.Unavailable -> unlocked = true
            is BiometricOutcome.Error -> errorMsg = res.message
        }
    }

    if (unlocked) {
        content()
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(
                    Icons.Default.Fingerprint,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Text(title, color = Color(0xFFE6F0F5))
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                }
                Button(
                    onClick = {
                        if (activity != null) {
                            scope.launch {
                                when (val r = Biometrics.authenticate(activity, title)) {
                                    BiometricOutcome.Success -> { unlocked = true; errorMsg = null }
                                    BiometricOutcome.Unavailable -> unlocked = true
                                    is BiometricOutcome.Error -> errorMsg = r.message
                                }
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp),
                ) { Text("Retry") }
            }
        }
    }
}
