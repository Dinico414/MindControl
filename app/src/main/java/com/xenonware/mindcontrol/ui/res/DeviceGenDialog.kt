package com.xenonware.mindcontrol.ui.res

import com.xenonware.mindcontrol.ui.res.hazeDialogProperties

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.xenon.mylibrary.res.XenonDialog
import com.xenonware.mindcontrol.R
import com.xenonware.mindcontrol.SettingsManager

/**
 * Asks the user which MindOne generation they are holding.
 *
 * Nothing in the Android SDK reports the casing generation, so this is the only way the app can
 * know whether the device has the Camera / Focus buttons and where the volume rocker sits. Shown on
 * every launch until the user either picks a generation with "Never show again" ticked.
 */
@Composable
fun DeviceGenPickerDialog(
    initialGen: SettingsManager.DeviceGen,
    onDismissRequest: () -> Unit,
    onGenSelected: (SettingsManager.DeviceGen, Boolean) -> Unit,
) {
    var selected by remember { mutableStateOf(initialGen) }
    var neverShowAgain by remember { mutableStateOf(false) }

    XenonDialog(
        properties = hazeDialogProperties(),
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.device_gen_title),
        confirmButtonText = stringResource(R.string.device_gen_confirm),
        onConfirmButtonClick = { onGenSelected(selected, neverShowAgain) },
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.device_gen_msg),
                    style = MaterialTheme.typography.bodyMedium
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeviceGenOption(
                        title = stringResource(R.string.device_gen_1_title),
                        description = stringResource(R.string.device_gen_1_desc),
                        selected = selected == SettingsManager.DeviceGen.GEN1,
                        onClick = { selected = SettingsManager.DeviceGen.GEN1 }
                    )
                    DeviceGenOption(
                        title = stringResource(R.string.device_gen_2_title),
                        description = stringResource(R.string.device_gen_2_desc),
                        selected = selected == SettingsManager.DeviceGen.GEN2,
                        onClick = { selected = SettingsManager.DeviceGen.GEN2 }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { neverShowAgain = !neverShowAgain }
                ) {
                    Checkbox(
                        checked = neverShowAgain,
                        onCheckedChange = { neverShowAgain = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.dont_show_again),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    )
}

@Composable
private fun DeviceGenOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
