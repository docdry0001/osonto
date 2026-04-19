package com.emergent.stryker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emergent.stryker.domain.Confidence

@Composable
fun ConfidenceChip(raw: String?, modifier: Modifier = Modifier) {
    val c = Confidence.from(raw)
    val bg = when (c) {
        Confidence.VERIFIED -> Color(0xFF1F3B2C)
        Confidence.LIKELY -> Color(0xFF3B331B)
        Confidence.UNVERIFIED -> Color(0xFF2A2F36)
    }
    val fg = when (c) {
        Confidence.VERIFIED -> Color(0xFF3DDC84)
        Confidence.LIKELY -> Color(0xFFFFC857)
        Confidence.UNVERIFIED -> Color(0xFF8FA1AD)
    }
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = c.label.uppercase(),
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
