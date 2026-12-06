package com.teja.ogplayer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teja.ogplayer.data.update.UpdateManager
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.OGColors
import com.teja.ogplayer.ui.theme.SongFont

private val Red = Color(0xFFFF0000)

@Composable
fun UpdateDialog() {
    val ctx = LocalContext.current
    val info = UpdateManager.available
    if (!UpdateManager.showDialog || info == null) return

    val ready = UpdateManager.readyFile
    val notes = info.notes
        .replace(Regex("(?m)^#+\\s*"), "")
        .replace("**", "")
        .replace(Regex("(?m)^[-*]\\s"), "• ")

    AlertDialog(
        onDismissRequest = { UpdateManager.showDialog = false },
        containerColor = OGColors.background,
        title = {
            Column {
                Text("Update available", fontFamily = HeadingFont, color = Red, fontSize = 20.sp)
                Text("v${UpdateManager.currentVersion(ctx)}  →  v${info.version}",
                    fontFamily = SongFont, color = OGColors.secondaryText, fontSize = 12.sp)
            }
        },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                Text("What's new", fontFamily = HeadingFont, color = OGColors.primaryText, fontSize = 15.sp)
                Spacer(Modifier.width(4.dp))
                Text(notes, fontFamily = SongFont, color = OGColors.secondaryText, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp))
                if (UpdateManager.downloading) {
                    Text("Downloading update...", fontFamily = SongFont, color = Red, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 12.dp))
                }
            }
        },
        confirmButton = {
            Text(
                when {
                    ready != null -> "Install"
                    UpdateManager.downloading -> "Downloading..."
                    else -> "Update"
                },
                fontFamily = HeadingFont, color = Red,
                modifier = Modifier.clickable(enabled = !UpdateManager.downloading) {
                    if (ready != null) UpdateManager.install(ctx, ready)
                    else UpdateManager.download(ctx, info)
                }.padding(10.dp)
            )
        },
        dismissButton = {
            Row {
                Text("Skip", fontFamily = HeadingFont, color = OGColors.secondaryText,
                    modifier = Modifier.clickable { UpdateManager.skip(ctx) }.padding(10.dp))
                Text("Later", fontFamily = HeadingFont, color = OGColors.secondaryText,
                    modifier = Modifier.clickable { UpdateManager.showDialog = false }.padding(10.dp))
            }
        }
    )
}