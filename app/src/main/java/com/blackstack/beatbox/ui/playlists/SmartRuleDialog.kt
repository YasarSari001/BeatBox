package com.blackstack.beatbox.ui.playlists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.library.SmartPlaylistRule
import java.util.UUID

/** Kullanıcı tanımlı akıllı liste kuralı oluşturma diyaloğu. */
@Composable
fun SmartRuleDialog(
    strings: Strings,
    onSave: (SmartPlaylistRule) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var minRating by remember { mutableIntStateOf(0) }
    var durationPreset by remember { mutableIntStateOf(0) } // 0=any, 1=<3m, 2=3-5m, 3=>5m
    var addedDays by remember { mutableIntStateOf(0) }
    var neverPlayedOnly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.get("smart_rule_new"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.get("smart_rule_name")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(strings.get("smart_rule_min_rating"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 3, 4, 5).forEach { value ->
                        RuleOptionChip(
                            label = if (value == 0) strings.get("smart_rule_any") else "$value★+",
                            selected = minRating == value,
                            onClick = { minRating = value },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Text(strings.get("smart_rule_duration"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        0 to strings.get("smart_rule_any"),
                        1 to "<3m",
                        2 to "3–5m",
                        3 to ">5m",
                    ).forEach { (id, label) ->
                        RuleOptionChip(
                            label = label,
                            selected = durationPreset == id,
                            onClick = { durationPreset = id },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Text(strings.get("smart_rule_added"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 7, 30).forEach { days ->
                        RuleOptionChip(
                            label = if (days == 0) strings.get("smart_rule_any")
                            else strings.get("smart_rule_days").replace("%d", days.toString()),
                            selected = addedDays == days,
                            onClick = { addedDays = days },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.get("smart_rule_never_played"),
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = neverPlayedOnly, onCheckedChange = { neverPlayedOnly = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val (minSec, maxSec) = when (durationPreset) {
                        1 -> 0 to 180
                        2 -> 180 to 300
                        3 -> 300 to 0
                        else -> 0 to 0
                    }
                    onSave(
                        SmartPlaylistRule(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            minRating = minRating,
                            minDurationSec = minSec,
                            maxDurationSec = maxSec,
                            addedWithinDays = addedDays,
                            neverPlayedOnly = neverPlayedOnly,
                        )
                    )
                    onDismiss()
                }
            ) {
                Text(strings.get("save"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.get("cancel")) }
        },
        shape = RoundedCornerShape(24.dp),
    )
}

@Composable
private fun RuleOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, if (selected) primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        )
    }
}
