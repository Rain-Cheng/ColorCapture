package com.colortell.app.feature.palette

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colortell.app.core.color.HarmonyType
import com.colortell.app.ui.components.ColorChip
import com.colortell.app.ui.icons.ContentCopyIcon
import com.colortell.app.ui.icons.DeleteIcon
import kotlinx.coroutines.delay

@Composable
fun PaletteScreen(onNavigate: (String) -> Unit = {}) {
    val vm: PaletteViewModel = viewModel()
    val baseHex by vm.baseHex.collectAsState()
    val saved by vm.savedPalettes.collectAsState()
    val context = LocalContext.current

    vm.saveMessage?.let { msg ->
        // 以保存序号而非消息文本为 key：同分钟内重复保存同一方案时文本可能完全相同，
        // 序号递增保证每条提示都重新计时完整的 2 秒
        LaunchedEffect(vm.saveSeq) {
            delay(2000)
            vm.saveMessage = null
        }
        Text(msg, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ColorChip(baseHex, size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("基准色", style = MaterialTheme.typography.titleSmall)
                        Text(baseHex, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        val schemes = vm.schemesFor(baseHex)
        items(HarmonyType.entries.toList()) { type ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(type.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.saveScheme(baseHex, type) }) { Text("保存色板") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorChip(baseHex, size = 44.dp)
                        schemes[type].orEmpty().forEach { rgb ->
                            ColorChip(rgb.toHex(), size = 44.dp, onClick = { vm.setBase(rgb.toHex()) })
                        }
                    }
                }
            }
        }
        item { Text("收藏色板", style = MaterialTheme.typography.titleMedium) }
        items(saved, key = { it.id }) { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            copyText(context, p.colors.joinToString("\n"))
                        }) { Icon(ContentCopyIcon, contentDescription = "复制色值") }
                        IconButton(onClick = { vm.deletePalette(p) }) { Icon(DeleteIcon, contentDescription = "删除") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        p.colors.take(8).forEach { hex ->
                            ColorChip(hex, size = 36.dp, onClick = { vm.setBase(hex) })
                        }
                    }
                }
            }
        }
        if (saved.isEmpty()) {
            item { Text("还没有收藏的色板，点击上方“保存色板”收藏喜欢的配色方案。", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Color Capture", text))
}
