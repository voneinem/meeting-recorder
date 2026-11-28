package app.meetingrecorder.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import app.meetingrecorder.R

/**
 * The photo count of a meeting list entry (specs/005-photo-indicator/contracts/photo-indicator-ui.md): a camera
 * symbol and "N photos", nothing when the meeting has no photos (FR-001 to FR-003). The text carries the meaning;
 * the symbol is decorative and not read by screen readers (FR-008).
 */
@Composable
fun PhotoIndicator(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(R.drawable.ic_photo), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(text = pluralStringResource(R.plurals.list_photo_count, count, count), style = MaterialTheme.typography.bodyMedium)
    }
}
