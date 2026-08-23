package com.app.chatapp.features.chatlist.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.chatapp.domain.model.BluetoothDeviceDomain

import androidx.compose.ui.tooling.preview.Preview
import com.app.chatapp.core.designsystem.ChatAppTheme

@Composable
fun DeviceItem(
    device: BluetoothDeviceDomain,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = device.name ?: "Unknown Device",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = device.address,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DeviceItemPreview() {
    ChatAppTheme {
        DeviceItem(
            device = BluetoothDeviceDomain(
                name = "Pixel 6 Pro",
                address = "00:11:22:33:44:55"
            ),
            onClick = {}
        )
    }
}
