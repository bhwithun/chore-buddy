package com.brian.chorebuddy.update

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.brian.chorebuddy.R

/** Automatic prompt, shown on top of whichever screen is open. */
@Composable
fun AutoUpdatePrompt() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var readyOffer by remember { mutableStateOf<ReleaseOffer?>(null) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_START) return@LifecycleEventObserver
            val activity = context.findActivity() ?: return@LifecycleEventObserver
            AppUpdate.refreshAsync(activity) { offer ->
                if (offer != null && AppUpdate.claimPrompt(activity, offer)) readyOffer = offer
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    readyOffer?.let { offer ->
        AlertDialog(
            onDismissRequest = { readyOffer = null },
            text = { Text(stringResource(R.string.update_ready, offer.versionName)) },
            confirmButton = {
                TextButton(onClick = {
                    readyOffer = null
                    context.findActivity()?.let { AppUpdate.startInstall(it, offer) }
                }) { Text(stringResource(R.string.update_install)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    readyOffer = null
                    AppUpdate.dismiss(context, offer.versionName)
                }) { Text(stringResource(R.string.update_later)) }
            },
        )
    }
}

private sealed interface UpdateNotice {
    data object Checking : UpdateNotice
    data object Current : UpdateNotice
    data class Available(val offer: ReleaseOffer) : UpdateNotice
    data object Failed : UpdateNotice
}

/** Installed version and manual check, at the bottom of the home screen. */
@Composable
fun UpdateSection() {
    val context = LocalContext.current
    val versionName = remember(context) { AppUpdate.installedVersionName(context) }
    var notice by remember { mutableStateOf<UpdateNotice?>(null) }
    var generation by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Chore Buddy $versionName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = {
            val current = ++generation
            val activity = context.findActivity()
            if (activity == null) {
                notice = UpdateNotice.Failed
            } else {
                notice = UpdateNotice.Checking
                AppUpdate.checkNow(activity) { result ->
                    if (generation == current) {
                        notice = when (result) {
                            is AppUpdate.Check.Update -> UpdateNotice.Available(result.offer)
                            AppUpdate.Check.Current -> UpdateNotice.Current
                            AppUpdate.Check.Failed -> UpdateNotice.Failed
                        }
                    }
                }
            }
        }) {
            Text("Check for updates")
        }
    }

    val shown = notice ?: return
    val message = when (shown) {
        UpdateNotice.Checking -> stringResource(R.string.update_checking)
        UpdateNotice.Current -> stringResource(R.string.update_current)
        is UpdateNotice.Available -> stringResource(R.string.update_available, shown.offer.versionName)
        UpdateNotice.Failed -> stringResource(R.string.update_failed)
    }
    val close = {
        generation += 1
        notice = null
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Check for updates") },
        text = { Text(message) },
        confirmButton = {
            if (shown is UpdateNotice.Available) {
                TextButton(onClick = {
                    close()
                    context.findActivity()?.let { AppUpdate.startInstall(it, shown.offer) }
                }) { Text(stringResource(R.string.update_install)) }
            }
        },
        dismissButton = {
            TextButton(onClick = close) { Text("Close") }
        },
    )
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
