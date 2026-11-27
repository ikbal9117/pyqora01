package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.IdentificationPipelineResult
import com.example.data.model.MatchStatus
import com.example.data.model.Question
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FormulaBlock
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MatchStatusBanner
import com.example.ui.components.VerificationBadge
import java.io.File

@Composable
fun AiChatAndScanScreen(
    initialModeTab: Int,
    chatSessions: List<ChatSession>,
    activeSessionId: String?,
    activeMessages: List<ChatMessage>,
    streamingReply: String?,
    chatError: String?,
    identificationState: UiState<IdentificationPipelineResult>?,
    pipelineStepLabel: String,
    onSelectSession: (String) -> Unit,
    onCreateNewSession: () -> Unit,
    onSendChatMessage: (String, Bitmap?) -> Unit,
    onRunIdentify: (Bitmap?, String) -> Unit,
    onClearIdentify: () -> Unit,
    onOpenMatchedQuestion: (Question) -> Unit
) {
    var selectedTab by rememberSaveable(initialModeTab) { mutableIntStateOf(initialModeTab) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Ask PYQora",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Ask AI", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("tab_ai_chat")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Scan Photo PYQ", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("tab_scan_identify")
                )
            }

            if (selectedTab == 0) {
                AiQuestionChatPane(
                    sessions = chatSessions,
                    activeSessionId = activeSessionId,
                    messages = activeMessages,
                    streamingReply = streamingReply,
                    chatError = chatError,
                    onSelectSession = onSelectSession,
                    onCreateNewSession = onCreateNewSession,
                    onSendMessage = onSendChatMessage
                )
            } else {
                QuestionPhotoScanPane(
                    identificationState = identificationState,
                    pipelineStepLabel = pipelineStepLabel,
                    onRunIdentify = onRunIdentify,
                    onClear = onClearIdentify,
                    onOpenMatchedQuestion = onOpenMatchedQuestion
                )
            }
        }
    }
}

@Composable
private fun AiQuestionChatPane(
    sessions: List<ChatSession>,
    activeSessionId: String?,
    messages: List<ChatMessage>,
    streamingReply: String?,
    chatError: String?,
    onSelectSession: (String) -> Unit,
    onCreateNewSession: () -> Unit,
    onSendMessage: (String, Bitmap?) -> Unit
) {
    val context = LocalContext.current
    val pyqColors = com.example.ui.theme.LocalPyqColors.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedBitmap = decodeBitmapFromUri(context, uri)
        }
    }

    val quickPrompts = listOf(
        "Why is the official option correct?",
        "Explain in simple language",
        "Explain the formula",
        "Solve using another method",
        "Give a shortcut",
        "Why are other options incorrect?",
        "What concept is being tested?"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Session switcher strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                AssistChip(
                    onClick = onCreateNewSession,
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("New Chat") }
                )
            }
            items(sessions, key = { it.id }) { session ->
                FilterChip(
                    selected = session.id == activeSessionId,
                    onClick = { onSelectSession(session.id) },
                    label = {
                        Text(
                            text = session.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 180.dp)
                        )
                    }
                )
            }
        }

        // Messages list
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingReply == null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Forum,
                        title = "PYQ Study Assistant",
                        subtitle = "Ask follow-up doubts on any opened PYQ, request alternative derivations, formulas, or attach a question photo."
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Top
                ) {
                    if (!isUser) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(pyqColors.cobaltContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = "PYQora Study Assistant",
                                tint = pyqColors.onCobaltContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Surface(
                        color = if (isUser) pyqColors.userBubbleBg else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ),
                        border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(max = 520.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (msg.hasImage) {
                                Text(
                                    text = "[Attached question image]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUser) pyqColors.onUserBubble else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) pyqColors.onUserBubble else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (streamingReply != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(pyqColors.cobaltContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = "PYQora Study Assistant",
                                tint = pyqColors.onCobaltContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "PYQora is thinking...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = streamingReply.ifBlank { "Analyzing question context..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (!chatError.isNullOrBlank()) {
                item { ErrorStateCard(message = chatError) }
            }
        }

        // Quick question prompt chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                AssistChip(
                    onClick = { onSendMessage(prompt, null) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Attached image thumbnail preview
        if (attachedBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = attachedBitmap!!.asImageBitmap(),
                    contentDescription = "Attached question photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text("Image attached", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { attachedBitmap = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove attached image")
                }
            }
        }

        // Message composer bar with crisp 1dp hairline divider
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(tonalElevation = 0.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Type your question...") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Attach image from gallery")
                        }
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(Modifier.width(8.dp))
                val canSend = (inputText.isNotBlank() || attachedBitmap != null) && streamingReply == null
                Surface(
                    shape = CircleShape,
                    color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSend) {
                            val text = inputText
                            val img = attachedBitmap
                            inputText = ""
                            attachedBitmap = null
                            onSendMessage(text, img)
                        }
                        .testTag("chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionPhotoScanPane(
    identificationState: UiState<IdentificationPipelineResult>?,
    pipelineStepLabel: String,
    onRunIdentify: (Bitmap?, String) -> Unit,
    onClear: () -> Unit,
    onOpenMatchedQuestion: (Question) -> Unit
) {
    val context = LocalContext.current
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var typedQuestion by rememberSaveable { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionMessage by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            previewBitmap = decodeBitmapFromUri(context, uri)
            cameraPermissionMessage = null
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            previewBitmap = decodeBitmapFromUri(context, uri)
        }
    }

    fun launchCameraCapture() {
        val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(capturesDir, "pyq_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionMessage = null
            launchCameraCapture()
        } else {
            cameraPermissionMessage = "Camera permission was denied. You can still pick a photo from your gallery or paste the question text."
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Identify & Solve a Past Question",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Upload a photo or paste question text to match verified past papers and view step-by-step solutions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) launchCameraCapture()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scan_take_photo_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Take Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scan_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }

                    if (!cameraPermissionMessage.isNullOrBlank()) {
                        ErrorStateCard(message = cameraPermissionMessage!!)
                    }

                    if (previewBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = "Selected question preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clickable { previewBitmap = null }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove image", modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remove", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = typedQuestion,
                        onValueChange = { typedQuestion = it },
                        label = { Text("Or type / paste question text") },
                        placeholder = { Text("e.g., A Carnot engine operates between 600 K and 300 K...") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_question_text_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onRunIdentify(previewBitmap, typedQuestion) },
                            enabled = (previewBitmap != null || typedQuestion.trim().length >= 5) &&
                                identificationState !is UiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("scan_submit_identify_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Identify & Solve", fontWeight = FontWeight.Bold)
                        }
                        if (identificationState != null) {
                            OutlinedButton(
                                onClick = {
                                    previewBitmap = null
                                    typedQuestion = ""
                                    onClear()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                }
            }
        }

        // Pipeline status / results
        when (identificationState) {
            is UiState.Loading -> {
                item {
                    LoadingStateView(
                        label = pipelineStepLabel.ifBlank { "Analyzing & matching question..." }
                    )
                }
            }

            is UiState.Error -> {
                item {
                    ErrorStateCard(
                        message = identificationState.message,
                        onRetry = { onRunIdentify(previewBitmap, typedQuestion) }
                    )
                }
            }

            is UiState.Success -> {
                val res = identificationState.data

                item {
                    val topBannerSubtitle = when (res.topMatchStatus) {
                        MatchStatus.EXACT -> {
                            val m = res.exactMatches.first()
                            "Verified match: ${m.question.examShortName} ${m.question.year} (${m.question.shift}) — ${m.question.subjectName}"
                        }
                        MatchStatus.NEAR -> "Possible historical variant found. Review matched candidates below."
                        MatchStatus.CONCEPT -> "No exact historical duplicate found, but conceptually similar PYQs exist."
                        MatchStatus.NONE -> "No exact historical match found. AI solved your supplied question without claiming it as a verified past paper."
                    }
                    MatchStatusBanner(
                        matchStatus = res.topMatchStatus,
                        confidencePercent = res.exactMatches.firstOrNull()?.confidencePercent
                            ?: res.possibleMatches.firstOrNull()?.confidencePercent,
                        subtitle = topBannerSubtitle
                    )
                }

                // OCR extraction details if photo was uploaded
                if (res.visionExtraction != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Extracted Question Text (OCR Confidence: ${res.visionExtraction.confidencePercent}%)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(res.visionExtraction.extractedText, style = MaterialTheme.typography.bodyMedium)
                                if (res.visionExtraction.diagramDescription.isNotBlank()) {
                                    Text(
                                        text = "Diagram: ${res.visionExtraction.diagramDescription}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Matched PYQ Cards (Exact / Possible / Conceptual)
                val allMatches = res.exactMatches + res.possibleMatches + res.conceptualMatches
                if (allMatches.isNotEmpty()) {
                    item {
                        Text(
                            text = "Matched Historical PYQs (${allMatches.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(allMatches.take(5), key = { it.question.id }) { m ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenMatchedQuestion(m.question) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${m.question.examShortName} ${m.question.year} • ${m.question.topicName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${m.matchStatus.wireValue.uppercase()} (${m.confidencePercent}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(m.question.questionText, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Text(m.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Grounded AI Explanation
                res.aiExplanation?.let { exp ->
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VerificationBadge(
                                        isOfficialVerified = exp.isOfficialAnswerVerified,
                                        label = if (exp.isOfficialAnswerVerified) "Official Answer: ${exp.answer}" else "AI Answer: ${exp.answer}"
                                    )
                                }
                                if (exp.solutionSteps.isNotEmpty()) {
                                    Text("Step-by-Step Solution", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    exp.solutionSteps.forEachIndexed { idx, step ->
                                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                if (exp.importantFormulas.isNotEmpty()) {
                                    Text("Key Formulas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    exp.importantFormulas.forEach { f -> FormulaBlock(formula = f) }
                                }
                                if (exp.conceptExplanation.isNotBlank()) {
                                    Text("Concept Tested", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(exp.conceptExplanation, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (exp.warnings.isNotEmpty()) {
                                    exp.warnings.forEach { w ->
                                        Text(
                                            text = "Note: $w",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            null -> Unit
        }
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
