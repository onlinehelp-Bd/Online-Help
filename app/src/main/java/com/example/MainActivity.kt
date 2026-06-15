package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SmsLog
import com.example.ui.SmsViewModel
import com.example.ui.TestSendStatus
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: SmsViewModel = viewModel()) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = Status, 1 = Logs, 2 = Settings

    // Permission States
    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECEIVE_SMS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    // Permission Request Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasSmsPermission = results[Manifest.permission.RECEIVE_SMS] ?: hasSmsPermission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotificationPermission = results[Manifest.permission.POST_NOTIFICATIONS] ?: hasNotificationPermission
        }
    }

    val isServiceActive by viewModel.isServiceActive.collectAsStateWithLifecycle()
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(GeoBackground),
        topBar = {
            HeaderBar()
        },
        bottomBar = {
            BottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(GeoBackground)
        ) {
            // Error banner if permissions are missing
            if (!hasSmsPermission) {
                PermissionRequestCard(
                    onGrantClick = {
                        val perms = mutableListOf(Manifest.permission.RECEIVE_SMS)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            perms.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        permissionLauncher.launch(perms.toTypedArray())
                    }
                )
            }

            // Crossfade content loaded based on selected tab
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                when (selectedTab) {
                    0 -> StatusTabContent(
                        viewModel = viewModel,
                        isServiceActive = isServiceActive,
                        allLogs = allLogs,
                        hasSmsPermission = hasSmsPermission
                    )
                    1 -> LogsTabContent(
                        viewModel = viewModel,
                        allLogs = allLogs
                    )
                    2 -> SettingsTabContent(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
fun HeaderBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(GeoBackground)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Menu Icon",
                tint = GeoTextSecondary
            )
            Text(
                text = "SMS Sync",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = GeoTextPrimary
            )
        }
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "More Options",
            tint = GeoTextSecondary
        )
    }
}

@Composable
fun PermissionRequestCard(onGrantClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("permission_request_card"),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDF0ED)),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF2C4BE))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Warning",
                    tint = Color(0xFF8C4F3D)
                )
                Text(
                    text = "SMS Permission Required",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF2E150D),
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "SMS Sync needs runtime permissions to identify incoming SMS messages. Please click Grant to proceed.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF5D3F35)
            )
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8C4F3D)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("grant_permission_button")
            ) {
                Text("Grant Access")
            }
        }
    }
}

@Composable
fun StatusTabContent(
    viewModel: SmsViewModel,
    isServiceActive: Boolean,
    allLogs: List<SmsLog>,
    hasSmsPermission: Boolean
) {
    val context = LocalContext.current
    val botToken by viewModel.botTokenState.collectAsStateWithLifecycle()
    val chatId by viewModel.chatIdState.collectAsStateWithLifecycle()

    // Filter today's synced count
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val syncedTodayCount = remember(allLogs) {
        allLogs.count { it.timestamp >= todayStart && it.status == "SUCCESS" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Service Status Card
        item {
            val cardBg = if (isServiceActive && hasSmsPermission) GeoStatusCardBg else GeoLilacBg
            val textColor = if (isServiceActive && hasSmsPermission) GeoStatusCardText else GeoTextPrimary
            val buttonColor = if (isServiceActive && hasSmsPermission) GeoStatusIndicator else GeoTextSecondary

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_card"),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Service Status",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isServiceActive && hasSmsPermission) Color(0xFF5D3F35) else GeoTextSecondary,
                                style = androidx.compose.ui.text.TextStyle(letterSpacing = 1.sp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isServiceActive && hasSmsPermission) "Active" else "Inactive",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(buttonColor)
                                .clickable { viewModel.toggleService(!isServiceActive) }
                                .testTag("service_status_toggle_fab"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isServiceActive && hasSmsPermission) Icons.Default.Check else Icons.Default.Close,
                                contentDescription = "Active Indicator",
                                tint = Color.White
                            )
                        }
                    }
                    Text(
                        text = if (isServiceActive && hasSmsPermission) {
                            "Forwarding incoming SMS messages to Telegram. Running in low-power background mode."
                        } else if (!hasSmsPermission) {
                            "Status is paused. App requires SMS permissions to listen and auto-forward messages."
                        } else {
                            "The synchronization service is currently disabled. Toggle service status to begin forwarding."
                        },
                        fontSize = 14.sp,
                        color = if (isServiceActive && hasSmsPermission) Color(0xFF5D3F35) else GeoTextSecondary,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        // Configuration Section Card
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Config Icon",
                        modifier = Modifier.size(14.dp),
                        tint = GeoTextSecondary
                    )
                    Text(
                        text = "CONFIGURATION",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoTextSecondary,
                        style = androidx.compose.ui.text.TextStyle(letterSpacing = 1.5.sp)
                    )
                }

                var isTokenVisible by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("config_preview_card")
                        .border(1.dp, GeoBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Bot Token Line
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Telegram Bot Token",
                                    fontSize = 12.sp,
                                    color = GeoTextTertiary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val displayBotToken = remember(botToken, isTokenVisible) {
                                    if (isTokenVisible) botToken else {
                                        if (botToken.length > 8) {
                                            botToken.take(4) + "••••••••" + botToken.takeLast(4)
                                        } else "••••••••"
                                    }
                                }
                                Text(
                                    text = displayBotToken,
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = GeoTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { isTokenVisible = !isTokenVisible },
                                modifier = Modifier.testTag("toggle_token_visibility_button")
                            ) {
                                Icon(
                                    imageVector = if (isTokenVisible) Icons.Default.Info else Icons.Default.Lock,
                                    contentDescription = "Toggle Token Eyes",
                                    tint = GeoPurpleAccent
                                )
                            }
                        }

                        Divider(color = GeoLilacBg, thickness = 1.dp)

                        // Chat ID Line
                        Column {
                            Text(
                                text = "Chat ID",
                                fontSize = 12.sp,
                                color = GeoTextTertiary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (chatId.isNotEmpty()) chatId else "Not Configured",
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                color = GeoTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Metrics Section Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Metric 1: Synced Today
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("synced_today_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = GeoLilacBg)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Synced Today",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = GeoTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = syncedTodayCount.toString(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = GeoTextPrimary
                        )
                    }
                }

                // Metric 2: Battery Usage
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("battery_usage_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = GeoLilacBg)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Battery Usage",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = GeoTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "< 1%",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenSuccess
                        )
                    }
                }
            }
        }

        // Quick Toggle Section
        item {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val isIgnoringBattery = if (pm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pm.isIgnoringBatteryOptimizations(context.packageName)
            } else {
                true
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                context.startActivity(intent)
                            }
                        } catch (e: Exception) {
                            val intentStr = Intent(Settings.ACTION_SETTINGS)
                            context.startActivity(Intent(intentStr))
                        }
                    }
                    .testTag("battery_optimization_toggle_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = GeoLilacBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery Optimization",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GeoTextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isIgnoringBattery) "Optimizations ignored for background safety" else "Optimizations present (tap to manage)",
                            fontSize = 12.sp,
                            color = GeoTextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(24.dp)
                            .clip(CircleShape)
                            .background(if (isIgnoringBattery) GeoPurpleAccent else GeoBorder)
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .align(if (isIgnoringBattery) Alignment.CenterEnd else Alignment.CenterStart)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LogsTabContent(
    viewModel: SmsViewModel,
    allLogs: List<SmsLog>
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Logs Header bar with clear option
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Transfer Logs",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GeoTextPrimary
                )
                Text(
                    text = "${allLogs.size} messages recorded",
                    fontSize = 12.sp,
                    color = GeoTextSecondary
                )
            }

            if (allLogs.isNotEmpty()) {
                TextButton(
                    onClick = { viewModel.clearLogHistory() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF8C4F3D)),
                    modifier = Modifier.testTag("clear_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Trash icon",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear All")
                }
            }
        }

        if (allLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Empty list icon",
                        tint = GeoTextTertiary,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "No messages synced yet",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Once the service is active, incoming messages will display in this list upon capture.",
                        fontSize = 13.sp,
                        color = GeoTextTertiary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("logs_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allLogs) { log ->
                    SmsLogItem(log = log)
                }
            }
        }
    }
}

@Composable
fun SmsLogItem(log: SmsLog) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy · HH:mm:ss", Locale.getDefault()) }
    val formattedDate = remember(log.timestamp) { dateFormat.format(Date(log.timestamp)) }
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("log_item_${log.id}"),
        colors = CardDefaults.cardColors(containerColor = GeoLilacBg),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = log.sender,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formattedDate,
                        fontSize = 11.sp,
                        color = GeoTextSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusText = if (log.status == "SUCCESS") "Forwarded" else "Failed"
                    val statusColor = if (log.status == "SUCCESS") GreenSuccess else Color(0xFFC04323)

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(statusColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Text(
                text = log.message,
                fontSize = 13.sp,
                color = GeoTextPrimary,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            if (expanded && log.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFEDE9))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Error Details: ${log.errorMessage}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFC04323)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsTabContent(viewModel: SmsViewModel) {
    val botToken by viewModel.botTokenState.collectAsStateWithLifecycle()
    val chatId by viewModel.chatIdState.collectAsStateWithLifecycle()
    val testStatus by viewModel.testSendStatus.collectAsStateWithLifecycle()

    var tokenInput by remember { mutableStateOf(botToken) }
    var chatIdInput by remember { mutableStateOf(chatId) }
    var testMessageInput by remember { mutableStateOf("Testing connection from my mobile phone!") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Form Section
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "API Credentials",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GeoTextPrimary
                )

                // Bot token Input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Telegram Bot Token",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoTextSecondary
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = {
                            tokenInput = it
                            viewModel.updateBotToken(it)
                        },
                        placeholder = { Text("E.g. 123456:ABC-DEF") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bot_token_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GeoTextPrimary,
                            unfocusedTextColor = GeoTextPrimary,
                            focusedBorderColor = GeoPurpleAccent,
                            unfocusedBorderColor = GeoBorder,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        singleLine = true
                    )
                }

                // Chat ID Input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Chat ID",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoTextSecondary
                    )
                    OutlinedTextField(
                        value = chatIdInput,
                        onValueChange = {
                            chatIdInput = it
                            viewModel.updateChatId(it)
                        },
                        placeholder = { Text("E.g. -100123456") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_id_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GeoTextPrimary,
                            unfocusedTextColor = GeoTextPrimary,
                            focusedBorderColor = GeoPurpleAccent,
                            unfocusedBorderColor = GeoBorder,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }

        // Help Instructions Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Tips Icon",
                            tint = GeoPurpleAccent
                        )
                        Text(
                            text = "How to find credentials:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = GeoTextPrimary
                        )
                    }

                    Text(
                        text = "1. Message @BotFather on Telegram to create a Bot and receive a Bot Token API key.\n" +
                               "2. Create a channel or group in Telegram, or start a direct chat with your new Bot.\n" +
                               "3. Forward a message to @userinfobot or open web.telegram.org to determine your Chat ID (needs to begin with a negative sign '-' for group chats).",
                        fontSize = 12.sp,
                        color = GeoTextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Connection testing tools
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "App Integration Test",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GeoTextPrimary
                )

                OutlinedTextField(
                    value = testMessageInput,
                    onValueChange = { testMessageInput = it },
                    placeholder = { Text("Enter a message text to transmit to Telegram") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_message_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GeoTextPrimary,
                        unfocusedTextColor = GeoTextPrimary,
                        focusedBorderColor = GeoPurpleAccent,
                        unfocusedBorderColor = GeoBorder,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                val buttonEnabled = remember(tokenInput, chatIdInput) {
                    tokenInput.isNotBlank() && chatIdInput.isNotBlank()
                }

                Button(
                    onClick = { viewModel.sendTestMessage(testMessageInput) },
                    enabled = buttonEnabled && testStatus !is TestSendStatus.Sending,
                    colors = ButtonDefaults.buttonColors(containerColor = GeoPurpleAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_test_message_button")
                ) {
                    Text(
                        text = if (testStatus is TestSendStatus.Sending) "Transmitting..." else "Trigger Test Transmission"
                    )
                }

                AnimatedVisibility(
                    visible = testStatus !is TestSendStatus.Idle,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val alertColor = when (testStatus) {
                        is TestSendStatus.Success -> GreenSuccess
                        is TestSendStatus.Error -> Color(0xFFC04323)
                        else -> GeoPurpleAccent
                    }

                    val alertBg = when (testStatus) {
                        is TestSendStatus.Success -> Color(0xFFEDF8E9)
                        is TestSendStatus.Error -> Color(0xFFFFEDE9)
                        else -> GeoLilacBg
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("test_status_card"),
                        colors = CardDefaults.cardColors(containerColor = alertBg),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val title = when (testStatus) {
                                    is TestSendStatus.Success -> "Transmission Succeeded"
                                    is TestSendStatus.Error -> "Transmission Failed"
                                    else -> "Sending..."
                                }
                                val desc = when (val s = testStatus) {
                                    is TestSendStatus.Success -> "Message successfully posted to Telegram bot."
                                    is TestSendStatus.Error -> "Error: ${s.message}"
                                    else -> "Sending message via Telegram network..."
                                }

                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = alertColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = desc,
                                    fontSize = 12.sp,
                                    color = GeoTextSecondary
                                )
                            }

                            IconButton(
                                onClick = { viewModel.resetTestStatus() },
                                modifier = Modifier.testTag("clear_test_alert_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Alert Icon",
                                    tint = alertColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .navigationBarsPadding()
            .testTag("bottom_nav_bar")
            .border(
                androidx.compose.foundation.BorderStroke(1.dp, GeoBorder.copy(alpha = 0.5f)),
                RoundedCornerShape(0.dp)
            ),
        containerColor = GeoLilacBg,
        tonalElevation = 0.dp
    ) {
        // Tab 0: Status
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Status icon"
                )
            },
            label = { Text("Status") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = GeoTextPrimary,
                selectedTextColor = GeoTextPrimary,
                indicatorColor = GeoPurpleLight,
                unselectedIconColor = GeoTextSecondary,
                unselectedTextColor = GeoTextSecondary
            ),
            modifier = Modifier.testTag("tab_status")
        )

        // Tab 1: Logs
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = {
                Icon(
                    imageVector = Icons.Default.List,
                    contentDescription = "Logs icon"
                )
            },
            label = { Text("Logs") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = GeoTextPrimary,
                selectedTextColor = GeoTextPrimary,
                indicatorColor = GeoPurpleLight,
                unselectedIconColor = GeoTextSecondary,
                unselectedTextColor = GeoTextSecondary
            ),
            modifier = Modifier.testTag("tab_logs")
        )

        // Tab 2: Settings
        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings icon"
                )
            },
            label = { Text("Settings") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = GeoTextPrimary,
                selectedTextColor = GeoTextPrimary,
                indicatorColor = GeoPurpleLight,
                unselectedIconColor = GeoTextSecondary,
                unselectedTextColor = GeoTextSecondary
            ),
            modifier = Modifier.testTag("tab_settings")
        )
    }
}
