package be.profy.satitimer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val AUTHOR = "Yuri Leikind"
private const val PUBLISHER = "Profy CommV"
private const val WEBSITE = "http://profy.be"

@Composable
fun AboutScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = Color(0xFFE3C170)
    val secondaryInk = ink.copy(alpha = 0.8f)
    val uriHandler = LocalUriHandler.current
    BackHandler(onBack = onClose)
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            fontSize = 28.sp,
            fontWeight = FontWeight.Light,
            color = ink,
        )
        Text(
            stringResource(R.string.version_n, BuildConfig.VERSION_NAME),
            fontSize = 13.sp,
            color = secondaryInk,
        )
        Text(
            stringResource(R.string.made_by, AUTHOR, PUBLISHER),
            fontSize = 16.sp,
            color = ink,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "profy.be",
            fontSize = 16.sp,
            color = Color(0xFFF2A93B),
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.clickable { uriHandler.openUri(WEBSITE) },
        )
        Text(
            stringResource(R.string.copyright),
            fontSize = 13.sp,
            color = secondaryInk,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(stringResource(R.string.licensed_under), fontSize = 13.sp, color = secondaryInk)
        Spacer(modifier = Modifier.weight(1f))
        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.close), color = ink)
        }
    }
}
