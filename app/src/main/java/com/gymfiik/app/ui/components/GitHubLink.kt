package com.gymfiik.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.gymfiik.app.R
import com.gymfiik.app.ui.theme.LocalAccentColor

@Composable
fun GitHubLink(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val accent = LocalAccentColor.current
    val noBrowserMessage = stringResource(R.string.github_no_browser)
    val openBrowserLabel = stringResource(R.string.github_open_browser)
    Row(
        modifier = modifier
            .clickable(onClickLabel = openBrowserLabel) { openGitHubProfile(context, noBrowserMessage) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_github),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "github.com/fiik-br",
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
        )
    }
}

private fun openGitHubProfile(context: Context, noBrowserMessage: String) {
    val intent = Intent(Intent.ACTION_VIEW, "https://github.com/fiik-br".toUri())
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, noBrowserMessage, Toast.LENGTH_SHORT).show()
    }
}
