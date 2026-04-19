package com.emergent.stryker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.emergent.stryker.ui.screens.AgentStep

@Composable
fun AgentStepper(current: AgentStep, modifier: Modifier = Modifier) {
    val steps = listOf(
        AgentStep.PLAN to "Plan",
        AgentStep.COLLECT to "Collect",
        AgentStep.EXTRACT to "Extract",
        AgentStep.REPORT to "Report",
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEach { (step, label) ->
            val state = when {
                current.ordinal > step.ordinal && current != AgentStep.ERROR -> 2 // done
                current == step -> 1 // active
                else -> 0 // pending
            }
            StepIcon(state)
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = when (state) {
                    2 -> MaterialTheme.colorScheme.primary
                    1 -> MaterialTheme.colorScheme.onBackground
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun StepIcon(state: Int) {
    when (state) {
        2 -> Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        1 -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
        else -> Icon(Icons.Filled.RadioButtonUnchecked, null, tint = Color(0xFF3A4550), modifier = Modifier.size(16.dp))
    }
}
