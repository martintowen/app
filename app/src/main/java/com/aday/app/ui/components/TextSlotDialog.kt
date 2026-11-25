package com.aday.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aday.app.model.SlotUiModel
import com.aday.app.ui.theme.AdayTheme

@Composable
fun TextSlotDialog(
    slot: SlotUiModel,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = AdayTheme.colors
    var draft by remember(slot.date, slot.slotIndex, slot.textContent) {
        mutableStateOf(slot.textContent)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .imePadding(),
            shape = RoundedCornerShape(10.dp),
            color = colors.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.8.dp, colors.border, RoundedCornerShape(10.dp))
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "文字记录",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${slot.date}  ·  ${slot.timeRangeLabel}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = colors.textMuted
                        )
                    }
                    if (draft.isNotBlank()) {
                        Text(
                            text = "清空",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.danger,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { draft = "" }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = colors.border)

                // Distraction-free Obsidian-like editor
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 380.dp)
                        .background(colors.boxBackground)
                        .padding(16.dp),
                    decorationBox = { innerTextField ->
                        if (draft.isEmpty()) {
                            Text(
                                text = "写下这个半小时里的所见所闻、灵感或想法...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textMuted
                            )
                        }
                        innerTextField()
                    }
                )

                HorizontalDivider(thickness = 0.6.dp, color = colors.border)

                // Bottom actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "取消",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onDismiss() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "保存",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.surface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.textPrimary)
                            .clickable { onSave(draft) }
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
