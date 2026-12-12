package com.aucta.riffl.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aucta.riffl.R
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.theme.Dock
import com.aucta.riffl.ui.theme.DockSurface
import com.aucta.riffl.ui.theme.DockText
import com.aucta.riffl.ui.theme.KeepGreen

/** Dark bottom dock with the screen's one primary action, as in design/explorateur.jpg. */
@Composable
fun LibraryDock(label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Dock, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .navigationBarsPadding()
            .padding(horizontal = ScreenPadding, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = KeepGreen,
                contentColor = Dock,
                disabledContainerColor = DockSurface,
                disabledContentColor = DockText.copy(alpha = 0.6f),
            ),
        ) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(10.dp))
            Icon(painterResource(R.drawable.ic_arrow_forward), null, Modifier.size(18.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(16.dp), tint = DockText)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.library_note), color = DockText, style = MaterialTheme.typography.bodySmall)
        }
    }
}
