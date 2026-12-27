package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CameraApi
import com.example.data.WifiBinder
import com.example.ui.screens.LiveScreen
import com.example.ui.screens.RecordingsScreen
import com.example.ui.screens.WaitingScreen
import com.example.ui.theme.DashCamTheme

class MainActivity : ComponentActivity() {
    private lateinit var binder: WifiBinder

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        binder = WifiBinder(this)
        setContent {
            DashCamTheme {
                DashCamApp(binder = binder)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        binder.release()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashCamApp(binder: WifiBinder) {
    var api by remember { mutableStateOf<CameraApi?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(binder) {
        binder.bind(
            onReady = { network ->
                api = CameraApi(CameraApi.client(network))
            },
            onLost = {
                api = null
            },
        )
    }

    val isConnected = api != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = if (isConnected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.padding(end = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isConnected) {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.secondary
                                            }
                                        ),
                                )
                                Text(
                                    text = stringResource(
                                        if (isConnected) R.string.wifi_badge_connected
                                        else R.string.wifi_badge_waiting
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isConnected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (isConnected && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) {
                                        Icons.Rounded.Videocam
                                    } else {
                                        Icons.Outlined.Videocam
                                    },
                                    contentDescription = stringResource(R.string.cd_live_tab),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_live)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("nav_tab_live"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 1) {
                                        Icons.Rounded.VideoLibrary
                                    } else {
                                        Icons.Outlined.VideoLibrary
                                    },
                                    contentDescription = stringResource(R.string.cd_recordings_tab),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_recordings)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("nav_tab_recordings"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isConnected && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 0) {
                                        Icons.Rounded.Videocam
                                    } else {
                                        Icons.Outlined.Videocam
                                    },
                                    contentDescription = stringResource(R.string.cd_live_tab),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_live)) },
                            modifier = Modifier.testTag("rail_tab_live"),
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == 1) {
                                        Icons.Rounded.VideoLibrary
                                    } else {
                                        Icons.Outlined.VideoLibrary
                                    },
                                    contentDescription = stringResource(R.string.cd_recordings_tab),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_recordings)) },
                            modifier = Modifier.testTag("rail_tab_recordings"),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val activeApi = api
                    if (activeApi == null) {
                        WaitingScreen(modifier = Modifier.fillMaxSize())
                    } else if (selectedTab == 0) {
                        LiveScreen(api = activeApi, modifier = Modifier.fillMaxSize())
                    } else {
                        RecordingsScreen(api = activeApi, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
