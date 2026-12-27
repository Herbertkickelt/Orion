package com.stellarorion.strategy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stellarorion.strategy.ui.theme.LocalHudAccent
import com.stellarorion.strategy.ui.theme.OrionColors

@Composable
fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    description: String? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = OrionColors.SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, OrionColors.BorderSubtle)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (description != null) {
                    Text(
                        description,
                        style = MaterialTheme.typography.labelSmall,
                        color = OrionColors.TextSecondary
                    )
                }
            }
            Switch(checked = checked, onCheckedChange = onChecked)
        }
    }
}

@Composable
fun <T> SettingSelectRow(
    label: String,
    options: List<T>,
    selectedIndex: Int,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    description: String? = null
) {
    val accent = LocalHudAccent.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = OrionColors.SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, OrionColors.BorderSubtle)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.labelSmall, color = OrionColors.TextSecondary)
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { idx, option ->
                    val active = idx == selectedIndex
                    OutlinedButton(
                        onClick = { onSelect(option) },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            1.dp,
                            if (active) accent else OrionColors.BorderSubtle
                        ),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            containerColor = if (active) accent.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text(
                            optionLabel(option),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) accent else OrionColors.TextSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
