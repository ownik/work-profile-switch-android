package com.ownik.workprofileswitch

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.ownik.workprofileswitch.ui.theme.WorkProfileSwitchTheme

// Keep the switch centered above the footer when there's room. In short windows
// the sections stack at their natural heights and scroll together.
private object MainScreenArrangement : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        val (notice, button, labels, footer) = sizes
        val footerTop = totalSize - footer
        val centeredTop = (footerTop - button) / 2
        val buttonTop = centeredTop.coerceAtMost(footerTop - labels - button).coerceAtLeast(notice)
        outPositions[0] = 0
        outPositions[1] = buttonTop
        outPositions[2] = buttonTop + button
        outPositions[3] = footerTop
    }
}

@Composable
fun MainScreen(
    hasPermission: Boolean,
    workProfileFound: Boolean,
    workProfileEnabled: Boolean,
    onToggleWorkProfile: suspend () -> Unit,
    onShowPermissionDialog: () -> Unit,
    onSupportDeveloper: () -> Unit,
) {
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            // Size the button against the safe viewport before scrolling removes the height limit.
            val buttonHeight = (maxHeight * 0.42f).coerceIn(120.dp, 320.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = MainScreenArrangement,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (!workProfileFound) {
                        WorkProfileNotFound()
                    } else if (!hasPermission) {
                        PermissionCard(onHowToGrantClick = onShowPermissionDialog)
                    }
                }

                PowerButton(
                    enabled = workProfileFound && hasPermission,
                    isOn = workProfileEnabled,
                    onClick = onToggleWorkProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(buttonHeight)
                )

                Column {
                    Spacer(modifier = Modifier.padding(vertical = 4.dp))

                    // Current state
                    Text(
                        text = if (workProfileEnabled) {
                            stringResource(R.string.work_profile_enabled)
                        } else {
                            stringResource(R.string.work_profile_disabled)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        color = if (workProfileEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )

                    Spacer(modifier = Modifier.padding(vertical = 2.dp))

                    Text(
                        text = if (workProfileEnabled) {
                            stringResource(R.string.tap_to_disable)
                        } else {
                            stringResource(R.string.tap_to_enable)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (workProfileEnabled) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),

                    )

                    Spacer(modifier = Modifier.padding(vertical = 2.dp))
                }

                MainScreenBottomBar(onSupportDeveloper = onSupportDeveloper)
            }
        }
    }
}

@Composable
fun MainScreenBottomBar(onSupportDeveloper: () -> Unit) {
    val context = LocalContext.current
    val githubUrl = stringResource(R.string.github_url)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),

    ) {
        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSupportDeveloper),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.buy_developer_coffee),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        githubUrl.toUri()
                    )
                    context.startActivity(intent)
                }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        )
        {
            val textStyle = MaterialTheme.typography.bodyMedium
            val density = LocalDensity.current
            val iconSize = with(density) {
                textStyle.fontSize.toDp()
            }

            Text(
                text = stringResource(R.string.view_source_on_github),
                style = textStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.padding(horizontal = 2.dp))

            Icon(
                painter = painterResource(id = R.drawable.github_invertocat_black),
                contentDescription = "",
                modifier = Modifier.size(iconSize * 1.3f)
            )
        }

        Spacer(modifier = Modifier.padding(vertical = 4.dp))

        Text(
            text = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_COMMIT})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true)
@Preview(name = "Landscape phone", widthDp = 640, heightDp = 360, showSystemUi = true)
@Preview(name = "Short window", widthDp = 960, heightDp = 600, showBackground = true)
@Composable
fun MainScreenPreview() {
    WorkProfileSwitchTheme(darkTheme = true) {
        MainScreen(
            hasPermission = false,
            workProfileFound = false,
            workProfileEnabled = false,
            onToggleWorkProfile = {},
            onShowPermissionDialog = {},
            onSupportDeveloper = {},
        )
    }
}