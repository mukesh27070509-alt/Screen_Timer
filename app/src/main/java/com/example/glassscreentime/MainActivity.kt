package com.example.glassscreentime

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.glassscreentime.ui.theme.GlassScreenTimeTheme
import com.example.glassscreentime.ui.theme.ios26Glass

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GlassScreenTimeTheme {
                ScreenTimeApp()
            }
        }
    }
}

@Composable
fun ScreenTimeApp() {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    var hasPermission by remember { mutableStateOf(UsageTracker.hasUsagePermission(context)) }
    var currentTab by remember { mutableIntStateOf(0) } // 0 = Dashboard, 1 = Limits

    var appList by remember { mutableStateOf(emptyList<AppUsageItem>()) }
    var totalLimitHours by remember { mutableFloatStateOf(UsageTracker.getTotalLimitHours(context)) }

    // Refresh data when tab changes or permission granted
    LaunchedEffect(hasPermission, currentTab) {
        hasPermission = UsageTracker.hasUsagePermission(context)
        if (hasPermission) {
            appList = UsageTracker.getTodayUsage(context)
        }
    }

    val totalMinutes = appList.sumOf { it.minutesUsed }
    val limitMinutes = (totalLimitHours * 60).toLong()
    val isTotalLimitReached = limitMinutes > 0 && totalMinutes >= limitMinutes

    // Solid White (Light) or Solid Black (Dark) Root Canvas
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle Ambient Blur Orbs behind the glass cards (for realistic iOS 26 refraction)
        Box(
            modifier = Modifier
                .size(260.dp)
                .offset(x = (-60).dp, y = 40.dp)
                .blur(90.dp)
                .background(
                    color = if (darkTheme) Color(0xFF0A84FF).copy(alpha = 0.22f)
                    else Color(0xFF007AFF).copy(alpha = 0.14f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(220.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 40.dp, y = (-80).dp)
                .blur(90.dp)
                .background(
                    color = if (darkTheme) Color(0xFFBF5AF2).copy(alpha = 0.18f)
                    else Color(0xFF5856D6).copy(alpha = 0.12f),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentTab == 0) "Screen Time" else "Limits",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (isTotalLimitReached && currentTab == 0) {
                    Box(
                        modifier = Modifier
                            .ios26Glass(cornerRadius = 50.dp, darkTheme = darkTheme)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Limit Reached",
                            color = Color(0xFFFF453A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (!hasPermission) {
                PermissionCard(darkTheme = darkTheme) {
                    UsageTracker.requestUsagePermission(context)
                }
            } else {
                if (currentTab == 0) {
                    DashboardView(
                        totalMinutes = totalMinutes,
                        totalLimitHours = totalLimitHours,
                        appList = appList,
                        darkTheme = darkTheme
                    )
                } else {
                    LimitsView(
                        totalLimitHours = totalLimitHours,
                        onTotalLimitChange = {
                            totalLimitHours = it
                            UsageTracker.setTotalLimitHours(context, it)
                        },
                        appList = appList,
                        onAppLimitChange = { pkg, mins ->
                            UsageTracker.setAppLimitMinutes(context, pkg, mins)
                            appList = UsageTracker.getTodayUsage(context)
                        },
                        darkTheme = darkTheme
                    )
                }
            }
        }

        // Floating iOS 26 Glass Bottom Navigation Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
                .ios26Glass(cornerRadius = 32.dp, darkTheme = darkTheme)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavPill(
                icon = Icons.Rounded.Timer,
                label = "Overview",
                selected = currentTab == 0,
                darkTheme = darkTheme
            ) { currentTab = 0 }

            NavPill(
                icon = Icons.Rounded.Tune,
                label = "Limits",
                selected = currentTab == 1,
                darkTheme = darkTheme
            ) { currentTab = 1 }
        }
    }
}

@Composable
fun DashboardView(
    totalMinutes: Long,
    totalLimitHours: Float,
    appList: List<AppUsageItem>,
    darkTheme: Boolean
) {
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    val progress = (totalMinutes / (totalLimitHours * 60f)).coerceIn(0f, 1f)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .ios26Glass(cornerRadius = 28.dp, darkTheme = darkTheme)
                    .padding(24.dp)
            ) {
                Text(
                    text = "TODAY'S USAGE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${hours}h ${mins}m",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (progress >= 1f) Color(0xFFFF453A) else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Daily Limit: ${String.format("%.1f", totalLimitHours)} hours",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                )
            }
        }

        item {
            Text(
                text = "Most Used Apps",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(appList) { app ->
            val reached = app.limitMinutes > 0 && app.minutesUsed >= app.limitMinutes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .ios26Glass(cornerRadius = 20.dp, darkTheme = darkTheme)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val limitText = if (app.limitMinutes > 0) "Limit: ${app.limitMinutes}m" else "No limit"
                    Text(
                        text = if (reached) "Limit Reached • $limitText" else limitText,
                        fontSize = 13.sp,
                        color = if (reached) Color(0xFFFF453A)
                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                    )
                }
                Text(
                    text = "${app.minutesUsed}m",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (reached) Color(0xFFFF453A) else MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun LimitsView(
    totalLimitHours: Float,
    onTotalLimitChange: (Float) -> Unit,
    appList: List<AppUsageItem>,
    onAppLimitChange: (String, Long) -> Unit,
    darkTheme: Boolean
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .ios26Glass(cornerRadius = 24.dp, darkTheme = darkTheme)
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassBottom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Total Daily Limit",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${String.format("%.1f", totalLimitHours)} hours / day",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Slider(
                    value = totalLimitHours,
                    onValueChange = onTotalLimitChange,
                    valueRange = 0.5f..12f,
                    steps = 22
                )
            }
        }

        item {
            Text(
                text = "Single App Limits",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(appList) { app ->
            var sliderValue by remember(app.limitMinutes) {
                mutableFloatStateOf(app.limitMinutes.toFloat())
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .ios26Glass(cornerRadius = 20.dp, darkTheme = darkTheme)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = app.appName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (sliderValue.toLong() == 0L) "No Limit" else "${sliderValue.toLong()}m",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    onValueChangeFinished = {
                        onAppLimitChange(app.packageName, sliderValue.toLong())
                    },
                    valueRange = 0f..180f,
                    steps = 17
                )
            }
        }
    }
}

@Composable
fun PermissionCard(darkTheme: Boolean, onGrant: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ios26Glass(cornerRadius = 28.dp, darkTheme = darkTheme)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Usage Access Required",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Allow Usage Access in Settings so this app can track your daily screen time and enforce your custom limits.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onGrant,
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Grant Permission")
        }
    }
}

@Composable
fun NavPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) {
                    if (darkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.1f)
                } else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(20.dp)
        )
        if (selected) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
