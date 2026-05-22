package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.NexusViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen {
    Home, Search, Reels, Inbox, Profile, Settings
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                NexusHQApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexusHQApp() {
    val context = LocalContext.current
    val viewModel: NexusViewModel = viewModel()
    val scope = rememberCoroutineScope()

    // State Collectors
    val currentUser by viewModel.currentUser.collectAsState()
    val feedPosts by viewModel.feedPosts.collectAsState()
    val reels by viewModel.reels.collectAsState()
    val allStories by viewModel.allStories.collectAsState()
    val allMessages by viewModel.allMessages.collectAsState()
    val allNotifications by viewModel.allNotifications.collectAsState()

    // Screen navigation
    var currentScreen by remember { mutableStateOf(Screen.Home) }
    var previousScreen by remember { mutableStateOf<Screen?>(null) }

    // Dialog state controllers
    var activeStoryView by remember { mutableStateOf<Story?>(null) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var activeSharePost by remember { mutableStateOf<Post?>(null) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showAddPostOverlay by remember { mutableStateOf(false) }
    var showAddStoryOverlay by remember { mutableStateOf(false) }
    var showFollowersDialog by remember { mutableStateOf<String?>(null) } // "followers" or "following"
    var showChatSettingsDialog by remember { mutableStateOf(false) }

    // Chat room direct message targeting
    var targetChatRecipient by remember { mutableStateOf("tanya_vibes") }

    // Custom App Config (Real-time update info togglers)
    var autoReplyEnabled by remember { mutableStateOf(true) }
    var customQuickReplyText by remember { mutableStateOf("नया अपडेट काफी कूल है! 🔥 Nexus App सर्वश्रेष्ठ है!") }
    var selectedChatThemeName by remember { mutableStateOf("क्लासिक स्लेट (Slate Black)") }

    // Toast action helper
    val triggerToast = { msg: String ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BrandBackground,
        bottomBar = {
            Column {
                HorizontalDivider(color = BrandContainer, thickness = 1.dp)
                NavigationBar(
                    containerColor = BrandBackground,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(72.dp),
                    tonalElevation = 0.dp
                ) {
                    val items = listOf(
                        Triple(Screen.Home, Icons.Filled.Home, Icons.Outlined.Home),
                        Triple(Screen.Search, Icons.Filled.Search, Icons.Outlined.Search),
                        Triple(Screen.Reels, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
                        Triple(Screen.Inbox, Icons.Filled.Send, Icons.Outlined.Send),
                        Triple(Screen.Profile, Icons.Filled.Person, Icons.Outlined.Person)
                    )

                    items.forEach { (screen, filledIcon, outlinedIcon) ->
                        val isSelected = currentScreen == screen
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                previousScreen = currentScreen
                                currentScreen = screen
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) filledIcon else outlinedIcon,
                                    contentDescription = screen.name,
                                    tint = if (isSelected) BrandAccentPurple else BrandTextSecondary,
                                    modifier = Modifier.size(26.dp)
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = BrandActivePill
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Main views with slide & scale transition
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(animationSpec = tween(150)))
                },
                label = "ScreenTransition"
            ) { target ->
                when (target) {
                    Screen.Home -> HomeScreen(
                        currentUser = currentUser,
                        feedPosts = feedPosts,
                        stories = allStories,
                        notifications = allNotifications,
                        onLikeClick = { post -> viewModel.toggleLikePost(post) },
                        onCommentClick = { post -> activeCommentsPost = post },
                        onShareClick = { post -> activeSharePost = post },
                        onStoryClick = { story ->
                            viewModel.markStoryAsViewed(story.id)
                            activeStoryView = story
                        },
                        onAddStoryClick = { showAddStoryOverlay = true },
                        onAddPostClick = { showAddPostOverlay = true },
                        onInboxClick = { currentScreen = Screen.Inbox },
                        onNotificationClick = { triggerToast("Nexus HQ सूचनाएं लाइव हैं! 🔔") }
                    )

                    Screen.Search -> SearchScreen(
                        feedPosts = feedPosts,
                        onPostClick = { post -> activeCommentsPost = post },
                        triggerToast = triggerToast
                    )

                    Screen.Reels -> ReelsScreen(
                        reels = reels,
                        onLikeClick = { post -> viewModel.toggleLikePost(post) },
                        onCommentClick = { post -> activeCommentsPost = post },
                        onShareClick = { post -> activeSharePost = post },
                        triggerToast = triggerToast
                    )

                    Screen.Inbox -> InboxScreen(
                        currentUser = currentUser,
                        messages = allMessages,
                        recipientUsername = targetChatRecipient,
                        onRecipientChange = { targetChatRecipient = it },
                        onSendMessage = { text ->
                            viewModel.sendChatMessage(text, targetChatRecipient)
                        },
                        onChatSettingsClick = { showChatSettingsDialog = true }
                    )

                    Screen.Profile -> ProfileScreen(
                        currentUser = currentUser,
                        posts = feedPosts.filter { it.username == currentUser?.username },
                        onEditProfileClick = { showEditProfile = true },
                        onSettingsClick = { currentScreen = Screen.Settings },
                        onFollowersClick = { type -> showFollowersDialog = type },
                        onPostClick = { post -> activeCommentsPost = post },
                        triggerToast = triggerToast
                    )

                    Screen.Settings -> SettingsScreen(
                        currentUser = currentUser,
                        autoReplyEnabled = autoReplyEnabled,
                        onAutoReplyToggle = { autoReplyEnabled = it },
                        customQuickReply = customQuickReplyText,
                        onQuickReplyChange = { customQuickReplyText = it },
                        selectedTheme = selectedChatThemeName,
                        onThemeSelect = { selectedChatThemeName = it },
                        onToggleVerification = {
                            currentUser?.let { user ->
                                viewModel.handleSignUpOrLogin(
                                    username = user.username,
                                    name = user.name,
                                    bio = user.bio,
                                    avatarUrl = user.avatarUrl
                                )
                                scope.launch {
                                    // Simulated VIP database updates
                                    val db = NexusDatabase.getDatabase(context)
                                    val currentObj = db.userDao().getUserById(user.username)
                                    if (currentObj != null) {
                                        db.userDao().insertUser(
                                            User(
                                                id = currentObj.id,
                                                name = currentObj.name,
                                                username = currentObj.username,
                                                bio = currentObj.bio,
                                                avatarUrl = currentObj.avatarUrl,
                                                postsCount = currentObj.postsCount,
                                                followersCount = currentObj.followersCount,
                                                followingCount = currentObj.followingCount,
                                                isLoggedIn = currentObj.isLoggedIn,
                                                isVerified = !currentObj.isVerified
                                            )
                                        )
                                        triggerToast(if (!currentObj.isVerified) "ब्लू टिक एक्टिवेट हो गया है! 💙✨ Verification Active!" else "ब्लू टिक हटा दिया गया है")
                                    }
                                }
                            }
                        },
                        onLogoutClick = {
                            viewModel.logout()
                            currentScreen = Screen.Profile
                            triggerToast("Nexus से लॉगआउट किया गया")
                        },
                        onBackClick = { currentScreen = previousScreen ?: Screen.Home }
                    )
                }
            }

            // --- EXTRA OVERLAYS ---

            // 1. Stories Viewer Overlay Dialog
            activeStoryView?.let { story ->
                var progress by remember { mutableStateOf(0f) }
                LaunchedEffect(story) {
                    progress = 0f
                    val duration = 4000
                    val interval = 40
                    for (i in 0..duration step interval) {
                        progress = i.toFloat() / duration
                        delay(interval.toLong())
                    }
                    activeStoryView = null
                }

                Dialog(
                    onDismissRequest = { activeStoryView = null },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    ) {
                        // Background image
                        AsyncImage(
                            model = story.contentUrl,
                            contentDescription = "Story Media",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        // Top gradient overlay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Black.copy(0.7f), Color.Transparent)
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            Spacer(modifier = Modifier.height(24.dp))
                            // Progress bar indicator
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = BrandAccentPurple,
                                trackColor = Color.White.copy(0.3f),
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Profile info row inside Story
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = story.userAvatar,
                                    contentDescription = "",
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, BrandAccentPurple, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = story.username,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    // Custom user verified check inside Stories
                                    val isUserVerified = story.username == currentUser?.username && currentUser?.isVerified == true
                                    val isDummyVerified = listOf("priya_creations", "kabir_travels", "tanya_vibes").contains(story.username)
                                    if (isUserVerified || isDummyVerified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified Status Indicator",
                                            tint = Color(0xFF2196F3),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = { activeStoryView = null }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close story view",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        // Text content overlay centered over story
                        if (story.textContent.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp)
                                    .background(
                                        Color.Black.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = story.textContent,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Quick interact textbox at bottom of story view
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp)
                                .align(Alignment.BottomCenter),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var replyText by remember { mutableStateOf("") }
                            TextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text("रिप्लाई करें (Reply)...", color = Color.LightGray, fontSize = 13.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(24.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = Color.White.copy(0.15f),
                                    unfocusedContainerColor = Color.White.copy(0.12f),
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                maxLines = 1,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    if (replyText.isNotEmpty()) {
                                        triggerToast("आपने स्टोरी का रिप्लाई भेजा: $replyText")
                                        viewModel.sendChatMessage("स्टोरी रिप्लाई: $replyText", story.username)
                                        replyText = ""
                                        activeStoryView = null
                                    }
                                })
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = {
                                triggerToast("स्टोरी को दिल भेजा ❤️")
                                activeStoryView = null
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Love reactive",
                                    tint = BrandHeartRed,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Comments Sheet Simulated Dialog
            activeCommentsPost?.let { post ->
                var commentTextState by remember { mutableStateOf("") }
                // Use list of mock comments that exist for this post, or default list
                val initialComments = remember(post.id) {
                    mutableStateListOf(
                        Pair("tanya_vibes", "अरे वाह! यह कमाल का वाइब्स है 💫✨"),
                        Pair("kabir_travels", "गजब की फोटोग्राफी है राजेश भाई! मज़ेदार 📸⛰️"),
                        Pair("priya_creations", "शानदार रंग और कम्पोजीशन! 😍👏")
                    )
                }

                Dialog(
                    onDismissRequest = { activeCommentsPost = null }
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(480.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            // Header of comment sheets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ChatBubble, contentDescription = "", tint = BrandAccentPurple)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "टिप्पणियाँ (Comments: ${post.commentsCount + initialComments.size - 3})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = BrandText
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = { activeCommentsPost = null }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close dialogue", tint = BrandTextSecondary)
                                }
                            }

                            HorizontalDivider(color = BrandBackground, modifier = Modifier.padding(vertical = 10.dp))

                            // Comments List
                            LazyColumn(
                                modifier = Modifier.weight(1f)
                            ) {
                                items(initialComments) { (author, text) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        // Avatar pick
                                        val avatar = when (author) {
                                            "tanya_vibes" -> "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"
                                            "kabir_travels" -> "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"
                                            "priya_creations" -> "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150"
                                            currentUser?.username -> currentUser?.avatarUrl ?: ""
                                            else -> "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150"
                                        }

                                        AsyncImage(
                                            model = avatar,
                                            contentDescription = "",
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = author,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandAccentPurple
                                                )
                                                // Verify badges inside comments
                                                if (author == currentUser?.username && currentUser?.isVerified == true) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Icon(
                                                        imageVector = Icons.Filled.Verified,
                                                        contentDescription = "",
                                                        tint = Color(0xFF2196F3),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = text,
                                                fontSize = 13.sp,
                                                color = BrandText
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Writing custom comments input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextField(
                                    value = commentTextState,
                                    onValueChange = { commentTextState = it },
                                    placeholder = { Text("एक कमेंट लिखें...", color = BrandTextSecondary) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp)),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = BrandBackground,
                                        unfocusedContainerColor = BrandBackground,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        focusedTextColor = BrandText,
                                        unfocusedTextColor = BrandText
                                    ),
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        if (commentTextState.trim().isNotEmpty()) {
                                            initialComments.add(Pair(currentUser?.username ?: "anonymous_user", commentTextState))
                                            commentTextState = ""
                                            triggerToast("कमेंट पब्लिश किया गया!")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandActivePill)
                                ) {
                                    Text("भेजें", color = BrandText)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Share Sheet Simulated Overlay
            activeSharePost?.let { post ->
                Dialog(onDismissRequest = { activeSharePost = null }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "पोस्ट शेयर करें (Share to)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandText
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Quick Action links
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        triggerToast("लिंक क्लिपबोर्ड में कॉपी हो गया! 📎 Copied Link!")
                                        activeSharePost = null
                                    }
                                    .background(BrandBackground, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "", tint = BrandAccentPurple)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("कॉपी लिंक (Copy Post URL Link)", color = BrandText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("nexus-hq.com/posts/${post.id}", color = BrandTextSecondary, fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("सीधे दोस्तों को इनबॉक्स में भेजें:", color = BrandTextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(8.dp))

                            val shareContacts = listOf(
                                Triple("tanya_vibes", "तन्या सक्सेना", "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"),
                                Triple("kabir_travels", "कबीर मल्होत्रा", "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"),
                                Triple("priya_creations", "प्रिया शर्मा", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150")
                            )

                            shareContacts.forEach { (username, displayVal, img) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.sendChatMessage("शेयर की गई पोस्ट: https://nexus-hq.com/posts/${post.id} \n\"${post.caption.take(28)}...\"", username)
                                            triggerToast("पोस्ट $displayVal को चैट पर भेज दी गई है! ✈️ Sent!")
                                            activeSharePost = null
                                            currentScreen = Screen.Inbox
                                            targetChatRecipient = username
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = img,
                                        contentDescription = "",
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(text = displayVal, color = BrandText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(text = "@$username", color = BrandTextSecondary, fontSize = 11.sp)
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = "भेजें",
                                        color = BrandAccentPurple,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .border(1.dp, BrandAccentPurple, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { activeSharePost = null },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBackground)
                            ) {
                                Text("बंद करें (Cancel)", color = BrandTextSecondary)
                            }
                        }
                    }
                }
            }

            // 4. Followers/Following List Dialog
            showFollowersDialog?.let { type ->
                Dialog(onDismissRequest = { showFollowersDialog = null }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = if (type == "followers") "आपके फॉलोअर्स (My Followers)" else "आपकी फॉलोइंग लिस्ट (Following)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandText,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            HorizontalDivider(color = BrandBackground, modifier = Modifier.padding(bottom = 10.dp))

                            // List of profiles
                            val listUsers = if (type == "followers") {
                                listOf(
                                    Triple("tanya_vibes", "तन्या सक्सेना", "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"),
                                    Triple("kabir_travels", "कबीर मल्होत्रा", "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"),
                                    Triple("priya_creations", "प्रिया शर्मा", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150")
                                )
                            } else {
                                listOf(
                                    Triple("kabir_travels", "कबीर मल्होत्रा", "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"),
                                    Triple("aarav_nexus", "आरव पटेल", "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150")
                                )
                            }

                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(listUsers) { (username, nameValue, img) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = img,
                                            contentDescription = "",
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = nameValue, color = BrandText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Icon(Icons.Filled.Verified, "", tint = Color(0xFF2196F3), modifier = Modifier.size(12.dp))
                                            }
                                            Text(text = "@$username", color = BrandTextSecondary, fontSize = 11.sp)
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        var isFollowingNow by remember { mutableStateOf(true) }
                                        Button(
                                            onClick = {
                                                isFollowingNow = !isFollowingNow
                                                triggerToast(if (isFollowingNow) "फॉलो किया गया" else "अनफॉलो किया गया" )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isFollowingNow) BrandBackground else BrandAccentPurple
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text(
                                                text = if (isFollowingNow) "हटाएं" else "फॉलो करें",
                                                color = BrandText,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { showFollowersDialog = null },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBackground)
                            ) {
                                Text("बंद करें (Exit)", color = BrandText)
                            }
                        }
                    }
                }
            }

            // 5. Add Custom Post Dialog Sheet
            if (showAddPostOverlay) {
                var postCaption by remember { mutableStateOf("") }
                var postImgUrl by remember { mutableStateOf("") }
                var isPostReel by remember { mutableStateOf(false) }

                // Quick presets
                val visualPresets = listOf(
                    "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800",
                    "https://images.unsplash.com/photo-1499750310107-5fef28a66643?w=800",
                    "https://images.unsplash.com/photo-1511556532299-8f662fc26c06?w=800",
                    "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800"
                )

                Dialog(onDismissRequest = { showAddPostOverlay = false }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "नई पोस्ट/रील जोड़े (Upload Media)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandText
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("शीर्षक (Post Caption):", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = postCaption,
                                onValueChange = { postCaption = it },
                                placeholder = { Text("क्या सोच रहे हैं आप? #viral", color = BrandTextSecondary) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text("इमेज/वीडियो यूआरएल (Image URL):", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = postImgUrl,
                                onValueChange = { postImgUrl = it },
                                placeholder = { Text("https://example.com/photo.jpg", color = BrandTextSecondary) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Quick Visual Presets:", color = BrandTextSecondary, fontSize = 11.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(visualPresets) { preset ->
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                1.dp,
                                                if (postImgUrl == preset) BrandAccentPurple else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { postImgUrl = preset }
                                    ) {
                                        AsyncImage(
                                            model = preset,
                                            contentScale = ContentScale.Crop,
                                            contentDescription = "",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Switch to specify if it is dynamic Reel
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isPostReel,
                                    onCheckedChange = { isPostReel = it },
                                    colors = CheckboxDefaults.colors(checkedColor = BrandAccentPurple)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("इसे रील सेक्शन में पब्लिश करें", color = BrandText, fontSize = 13.sp)
                                    Text("Vertical Swipe Reels feed", color = BrandTextSecondary, fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row {
                                Button(
                                    onClick = { showAddPostOverlay = false },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBackground)
                                ) {
                                    Text("कैंसिल", color = BrandText)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        val finalUrl = postImgUrl.ifEmpty { "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800" }
                                        viewModel.addNewPost(finalUrl, postCaption, isPostReel)
                                        triggerToast("बधाई हो, नई ${if (isPostReel) "रील" else "पोस्ट"} लाइव है! 🎉")
                                        showAddPostOverlay = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandAccentPurple)
                                ) {
                                    Text("पब्लिश", color = BrandBackground)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Add Custom Story Dialog Sheet
            if (showAddStoryOverlay) {
                var storyText by remember { mutableStateOf("") }
                var storyImgUrl by remember { mutableStateOf("") }

                val storyPresets = listOf(
                    "https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=800",
                    "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=800",
                    "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800",
                    "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150"
                )

                Dialog(onDismissRequest = { showAddStoryOverlay = false }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "नई स्टोरी लाइव करें (Create New Story)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandText
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("स्टोरी पर टेक्स्ट (Overlaid Text):", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = storyText,
                                onValueChange = { storyText = it },
                                placeholder = { Text("प्यारा सा स्टेटस...", color = BrandTextSecondary) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text("मीडिया बैकग्राउंड इमेज (Image URL):", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = storyImgUrl,
                                onValueChange = { storyImgUrl = it },
                                placeholder = { Text("खाली रखने पर डिफॉल्ट लगेगा", color = BrandTextSecondary) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Quick Presets:", color = BrandTextSecondary, fontSize = 11.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(storyPresets) { preset ->
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                1.dp,
                                                if (storyImgUrl == preset) BrandAccentPurple else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { storyImgUrl = preset }
                                    ) {
                                        AsyncImage(
                                            model = preset,
                                            contentScale = ContentScale.Crop,
                                            contentDescription = "",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row {
                                Button(
                                    onClick = { showAddStoryOverlay = false },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBackground)
                                ) {
                                    Text("कैंसिल", color = BrandText)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.addNewStory(
                                            imageUrl = storyImgUrl,
                                            textContent = storyText
                                        )
                                        triggerToast("आपकी लाइव स्टोरी अपडेट हो गई है! 💫")
                                        showAddStoryOverlay = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandAccentPurple)
                                ) {
                                    Text("पब्लिश करें", color = BrandBackground)
                                }
                            }
                        }
                    }
                }
            }

            // 7. Chat Settings Dialog (चैट सेटिंग स्क्रीन)
            if (showChatSettingsDialog) {
                Dialog(onDismissRequest = { showChatSettingsDialog = false }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "चैट सेटिंग्स (Conversation Settings)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandText
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Config Theme Option
                            Text("चैट वॉलपेपर / थीम (Wallpapers & Colors):", color = BrandTextSecondary, fontSize = 12.sp)
                            val themesChoices = listOf("क्लासिक स्लेट (Slate Black)", "नियॉन वेव (Neon Blue)", "अरोरा ग्लो (Aurora Green)")
                            themesChoices.forEach { option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedChatThemeName = option
                                            triggerToast("चैट बैकग्राउंड: $option लागू!")
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selectedChatThemeName == option,
                                        onClick = { selectedChatThemeName = option },
                                        colors = RadioButtonDefaults.colors(selectedColor = BrandAccentPurple)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(option, color = BrandText, fontSize = 13.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Auto-reply configurations
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = autoReplyEnabled,
                                    onCheckedChange = { autoReplyEnabled = it },
                                    colors = CheckboxDefaults.colors(checkedColor = BrandAccentPurple)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("ऑटो-रिप्लाई ऑन रखें (Auto-Reply Bot)", color = BrandText, fontSize = 13.sp)
                                    Text("दोस्त 1.5s में जवाब देंगे", color = BrandTextSecondary, fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("कस्टम ऑटो-मैसेज टेक्स्ट:", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = customQuickReplyText,
                                onValueChange = { customQuickReplyText = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                ),
                                textStyle = TextStyle(fontSize = 12.sp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    // Clear history action simulator
                                    triggerToast("मैसेज हिस्ट्री साफ़ की गई")
                                    showChatSettingsDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("क्लियर मैसेज हिस्ट्री (Clear History)", color = Color.White)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = { showChatSettingsDialog = false },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBackground),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("सेव और एग्जिट (Confirm)", color = BrandText)
                            }
                        }
                    }
                }
            }

            // 8. Custom Edit Profile Sheet
            if (showEditProfile && currentUser != null) {
                val current = currentUser!!
                var editName by remember { mutableStateOf(current.name) }
                var editBio by remember { mutableStateOf(current.bio) }
                var editAvatar by remember { mutableStateOf(current.avatarUrl) }

                val avatarPresets = listOf(
                    "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150",
                    "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150",
                    "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150",
                    "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150"
                )

                Dialog(onDismissRequest = { showEditProfile = false }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "प्रोफ़ाइल संपादित करें (Edit Profile Settings)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandText
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("अवातार फोटो presets (Choose avatar preset):", color = BrandTextSecondary, fontSize = 11.sp)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                items(avatarPresets) { preset ->
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .border(
                                                2.dp,
                                                if (editAvatar == preset) BrandAccentPurple else Color.Transparent,
                                                CircleShape
                                            )
                                            .clickable { editAvatar = preset }
                                    ) {
                                        AsyncImage(
                                            model = preset,
                                            contentDescription = "",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            Text("अवातार मनपसंद URL लिंक (Custom Avatar URL):", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = editAvatar,
                                onValueChange = { editAvatar = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                )
                            )

                            Text("दर्ज नाम (Name):", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = editName,
                                onValueChange = { editName = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                )
                            )

                            Text("परिचय/बायो (Bio):", color = BrandTextSecondary, fontSize = 12.sp)
                            TextField(
                                value = editBio,
                                onValueChange = { editBio = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = BrandBackground,
                                    unfocusedContainerColor = BrandBackground,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = BrandText,
                                    unfocusedTextColor = BrandText
                                )
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row {
                                Button(
                                    onClick = { showEditProfile = false },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBackground)
                                ) {
                                    Text("रद्द करें", color = BrandText)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.updateProfile(editName, editBio, editAvatar, current.isVerified)
                                        triggerToast("प्रोफ़ाइल अपडेट हो गई! ✨ Successful!")
                                        showEditProfile = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandAccentPurple)
                                ) {
                                    Text("सहेजें", color = BrandBackground)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- SCREEN: HOME SCREEN -------------------

@Composable
fun HomeScreen(
    currentUser: User?,
    feedPosts: List<Post>,
    stories: List<Story>,
    notifications: List<Notification>,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onStoryClick: (Story) -> Unit,
    onAddStoryClick: () -> Unit,
    onAddPostClick: () -> Unit,
    onInboxClick: () -> Unit,
    onNotificationClick: () -> Unit
) {
    var showNotifDrop by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBackground)
    ) {
        // Top Custom elegant Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nexus HQ",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = BrandAccentPurple,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.weight(1f)
            )

            // Notifications badge icon
            Box {
                IconButton(onClick = { showNotifDrop = !showNotifDrop }) {
                    BadgedBox(
                        badge = {
                            if (notifications.isNotEmpty()) {
                                Badge(containerColor = BrandHeartRed) {
                                    Text("${notifications.size}", color = Color.White)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Live alerts",
                            tint = BrandText
                        )
                    }
                }

                DropdownMenu(
                    expanded = showNotifDrop,
                    onDismissRequest = { showNotifDrop = false },
                    modifier = Modifier
                        .background(BrandContainer)
                        .width(320.dp)
                ) {
                    Text(
                        text = "ताज़ा अपडेट्स व सूचनाएं (Live Alert Logs)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BrandAccentPurple,
                        modifier = Modifier.padding(12.dp)
                    )
                    HorizontalDivider(color = BrandBackground)

                    if (notifications.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("कोई नई सूचना नहीं है", fontSize = 12.sp, color = BrandTextSecondary) },
                            onClick = {}
                        )
                    } else {
                        notifications.take(5).forEach { alert ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    AsyncImage(
                                        model = alert.userAvatar.ifEmpty { "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150" },
                                        contentDescription = "",
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                    )
                                },
                                text = {
                                    Column {
                                        Text(alert.title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BrandText)
                                        Text(alert.description, fontSize = 11.sp, color = BrandTextSecondary)
                                    }
                                },
                                onClick = {
                                    showNotifDrop = false
                                }
                            )
                        }
                    }
                }
            }

            // Chat messenger inbox launch button
            IconButton(onClick = onInboxClick) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Inbox",
                    tint = BrandText
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Horizontal Ephemeral Stories Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "स्टोरीज (Stories)",
                        color = BrandText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Upload button
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onAddStoryClick() }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(BrandContainer)
                                    .border(2.dp, BrandAccentPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add story status",
                                    tint = BrandAccentPurple,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Your Story",
                                fontSize = 11.sp,
                                color = BrandTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Listed Stories
                    items(stories) { story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onStoryClick(story) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.dp,
                                        brush = if (story.isViewed) {
                                            Brush.linearGradient(listOf(Color(0xFF44474E), Color(0xFF44474E)))
                                        } else {
                                            Brush.linearGradient(listOf(BrandAccentPurple, Color(0xFF381E72)))
                                        },
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                            ) {
                                AsyncImage(
                                    model = story.userAvatar,
                                    contentDescription = "Story owner thumbnail",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = story.username,
                                fontSize = 11.sp,
                                color = BrandTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(62.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Mid Create Post Bar Widget
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .background(BrandContainer, RoundedCornerShape(16.dp))
                        .clickable { onAddPostClick() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = currentUser?.avatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150",
                        contentDescription = "Client Avatar",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "राजेश, नई फोटो/वीडियो पोस्ट या रील शेयर करें... 📸✨",
                        color = BrandTextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = "Post Button",
                        tint = BrandAccentPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Photo/Video Feed Label
                Text(
                    text = "हॉट फ़ीड (Trending Photos & Videos)",
                    color = BrandText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // Feed List
            if (feedPosts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("कोई फीड उपलब्ध नहीं है। पहली पोस्ट लोड हो रही है...", color = BrandTextSecondary)
                    }
                }
            } else {
                items(feedPosts) { post ->
                    FeedPostCard(
                        post = post,
                        currentUser = currentUser,
                        onLikeClick = { onLikeClick(post) },
                        onCommentClick = { onCommentClick(post) },
                        onShareClick = { onShareClick(post) }
                    )
                }
            }
        }
    }
}

@Composable
fun FeedPostCard(
    post: Post,
    currentUser: User?,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        colors = CardDefaults.cardColors(containerColor = BrandContainer),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = post.userAvatar,
                    contentDescription = "Post user avatar icon",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.username,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BrandText
                        )
                        // Dynamic Verified Blue badge status for users or matches
                        val isUserVerified = post.username == currentUser?.username && currentUser?.isVerified == true
                        val isDummyVerified = listOf("priya_creations", "kabir_travels", "tanya_vibes").contains(post.username)
                        if (isUserVerified || isDummyVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified users check",
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = "10 मिनट पहले (Nexus HQ Live)",
                        color = BrandTextSecondary,
                        fontSize = 10.sp
                    )
                }
                IconButton(onClick = onShareClick) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Post detail settings option",
                        tint = BrandTextSecondary
                    )
                }
            }

            // Visual media
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = post.contentUrl,
                    contentDescription = "Feed Picture content",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Simulating Video play icons indicator overlays if contentType == "video"
                if (post.contentType == "video") {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Reel preview indicator",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Interactive details row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLikeClick) {
                    Icon(
                        imageVector = if (post.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Heart love toggle",
                        tint = if (post.isLikedByMe) BrandHeartRed else BrandText,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "${post.likesCount}",
                    color = BrandText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(onClick = onCommentClick) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubble,
                        contentDescription = "App comment list toggler",
                        tint = BrandText
                    )
                }
                Text(
                    text = "${post.commentsCount + 3}",
                    color = BrandText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onShareClick) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share popup click icon trigger",
                        tint = BrandText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Post caption and description text space
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp)
                    .padding(bottom = 14.dp)
            ) {
                Text(
                    text = post.caption,
                    fontSize = 12.sp,
                    color = BrandText,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// ------------------- SCREEN: SEARCH TAB (TRENDING CONTENTS GRIDS) -------------------

@Composable
fun SearchScreen(
    feedPosts: List<Post>,
    onPostClick: (Post) -> Unit,
    triggerToast: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredPosts = remember(searchQuery, feedPosts) {
        if (searchQuery.trim().isEmpty()) {
            feedPosts
        } else {
            feedPosts.filter {
                it.caption.lowercase().contains(searchQuery.lowercase()) ||
                        it.username.lowercase().contains(searchQuery.lowercase())
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBackground)
            .padding(16.dp)
    ) {
        Text(
            text = "ट्रेंडिंग गैलरी (Discover & Search)",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = BrandText,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Live beautiful text find/search box
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("दोस्त, टैग, या स्थान सर्च करें...", color = BrandTextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "", tint = BrandAccentPurple) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "", tint = BrandTextSecondary)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp)),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = BrandContainer,
                unfocusedContainerColor = BrandContainer,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = BrandText,
                unfocusedTextColor = BrandText
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Grid contents display layout
        if (filteredPosts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Info, "", tint = BrandTextSecondary, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("कोई परिणाम नहीं मिले (No Posts Match Search Query)", color = BrandTextSecondary, fontSize = 13.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filteredPosts) { post ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1.1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandContainer)
                            .clickable {
                                onPostClick(post)
                                triggerToast("पोस्ट विवरण लोड किया गया")
                            }
                    ) {
                        AsyncImage(
                            model = post.contentUrl,
                            contentDescription = "",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        // If video content type label
                        if (post.contentType == "video" || post.isReel) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = "",
                                tint = Color.White.copy(0.85f),
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                            )
                        }

                        // Hot rating value tags
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .background(Color.Black.copy(0.45f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Favorite, "", tint = BrandHeartRed, modifier = Modifier.size(10.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("${post.likesCount}", color = Color.White, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- SCREEN: REELS (VERTICAL SCRIP SWIPER SIMMED) -------------------

@Composable
fun ReelsScreen(
    reels: List<Post>,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    triggerToast: (String) -> Unit
) {
    var activeReelIndex by remember { mutableStateOf(0) }

    val activeReel = remember(activeReelIndex, reels) {
        if (reels.isNotEmpty() && activeReelIndex in reels.indices) {
            reels[activeReelIndex]
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (activeReel == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("कोई रील वीडियो उपलब्ध नहीं है।", color = Color.White)
            }
        } else {
            // Simulated player element
            AsyncImage(
                model = activeReel.contentUrl,
                contentDescription = "Reel video backdrop player",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Dynamic Gradient Overlay bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.6f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(0.85f))
                        )
                    )
            )

            // Right interaction panel over vertical reels
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 40.dp, end = 16.dp)
                    .width(60.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Like action click
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { onLikeClick(activeReel) },
                        modifier = Modifier
                            .background(Color.Black.copy(0.5f), CircleShape)
                            .size(46.dp)
                    ) {
                        Icon(
                            imageVector = if (activeReel.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "",
                            tint = if (activeReel.isLikedByMe) BrandHeartRed else Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${activeReel.likesCount}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Comment action
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { onCommentClick(activeReel) },
                        modifier = Modifier
                            .background(Color.Black.copy(0.5f), CircleShape)
                            .size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubble,
                            contentDescription = "",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${activeReel.commentsCount + 10}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Share action
                IconButton(
                    onClick = { onShareClick(activeReel) },
                    modifier = Modifier
                        .background(Color.Black.copy(0.5f), CircleShape)
                        .size(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = Color.White
                    )
                }

                // Vertical scroll NEXT reels switcher helper
                IconButton(
                    onClick = {
                        if (reels.isNotEmpty()) {
                            activeReelIndex = (activeReelIndex + 1) % reels.size
                            triggerToast("अगली रील लोड की गई (Vertical Swipe/Scroll)")
                        }
                    },
                    modifier = Modifier
                        .background(BrandAccentPurple.copy(0.8f), CircleShape)
                        .size(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Swipe up reel",
                        tint = BrandBackground
                    )
                }
            }

            // Left caption overlay bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 30.dp, start = 16.dp)
                    .fillMaxWidth(0.75f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = activeReel.userAvatar,
                        contentDescription = "",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = activeReel.username,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Filled.Verified, "", tint = Color(0xFF2196F3), modifier = Modifier.size(13.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = activeReel.caption,
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Beautiful scrolling music row indicator
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MusicNote, "", tint = BrandAccentPurple, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = activeReel.audioTrack,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ------------------- SCREEN: DIRECT INBOX CHAT MESSENGER (REAL-TIME ENGINE) -------------------

@Composable
fun InboxScreen(
    currentUser: User?,
    messages: List<Message>,
    recipientUsername: String,
    onRecipientChange: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onChatSettingsClick: () -> Unit
) {
    var chatMessageInput by remember { mutableStateOf("") }

    val listRecipients = listOf(
        Triple("tanya_vibes", "तन्या सक्सेना (Tanya)", "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"),
        Triple("kabir_travels", "कबीर मल्होत्रा (Kabir)", "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"),
        Triple("priya_creations", "प्रिया शर्मा (Priya)", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBackground)
    ) {
        // Chat contacts headers list
        Text(
            text = "सक्रिय संवाद (Direct Active Chats)",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = BrandText,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(listRecipients) { (uname, dname, avatar) ->
                val isActive = uname == recipientUsername
                Card(
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .clickable { onRecipientChange(uname) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) BrandActivePill else BrandContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = if (isActive) BorderStroke(1.dp, BrandAccentPurple) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            AsyncImage(
                                model = avatar,
                                contentDescription = "",
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                            )
                            // Live Status Green Dot Indicator on active target contact
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.Green)
                                    .border(1.dp, BrandBackground, CircleShape)
                                    .align(Alignment.BottomEnd)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(dname, color = BrandText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("@$uname", color = BrandTextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chats details area representing messaging
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = BrandContainer)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Chats targets user details
                val currentTargetObj = listRecipients.first { it.first == recipientUsername }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandActivePill.copy(0.4f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = currentTargetObj.third,
                        contentDescription = "Recipient status image",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(currentTargetObj.second, color = BrandText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Filled.Verified, "", tint = Color(0xFF2196F3), modifier = Modifier.size(12.dp))
                        }
                        Text("सक्रिय (Online) • Real-time Active", color = Color.Green, fontSize = 10.sp)
                    }

                    // Dynamic "Chat Setting (चैट सेटिंग)" launcher icon button requested by user
                    IconButton(onClick = onChatSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Chat settings",
                            tint = BrandAccentPurple
                        )
                    }
                }

                // Messages Lists Box
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Filter messages only belonging to Rajesh/Current recipient
                    val conversationMessages = messages.filter {
                        (it.senderId == currentUser?.username && !it.isReceived) ||
                                (it.senderId == recipientUsername && it.isReceived) ||
                                (it.senderId != currentUser?.username && it.senderId == recipientUsername)
                    }

                    items(conversationMessages) { msg ->
                        val isMe = !msg.isReceived
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            if (!isMe) {
                                AsyncImage(
                                    model = msg.senderAvatar,
                                    contentDescription = "",
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .align(Alignment.Bottom)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isMe) 16.dp else 4.dp,
                                            bottomEnd = if (isMe) 4.dp else 16.dp
                                        )
                                    )
                                    .background(if (isMe) BrandActivePill else BrandBackground)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    color = BrandText,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BrandBackground, thickness = 1.dp)

                // Quick smart response prompts for user efficiency
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickPrompts = listOf("अरे वाह!", "हेलो दोस्त 👋", "क्या हाल है?", "शानदार 👍")
                    quickPrompts.forEach { prompt ->
                        Text(
                            text = prompt,
                            color = BrandAccentPurple,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .border(1.dp, BrandAccentPurple.copy(0.4f), RoundedCornerShape(12.dp))
                                .clickable { onSendMessage(prompt) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Keyboard message typed text fields
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = chatMessageInput,
                        onValueChange = { chatMessageInput = it },
                        placeholder = { Text("मैसेज टाइप करें...", color = BrandTextSecondary) },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = BrandBackground,
                            unfocusedContainerColor = BrandBackground,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = BrandText,
                            unfocusedTextColor = BrandText
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (chatMessageInput.trim().isNotEmpty()) {
                                onSendMessage(chatMessageInput)
                                chatMessageInput = ""
                            }
                        })
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            if (chatMessageInput.trim().isNotEmpty()) {
                                onSendMessage(chatMessageInput)
                                chatMessageInput = ""
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = BrandActivePill)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "", tint = BrandText)
                    }
                }
            }
        }
    }
}

// ------------------- SCREEN: PROFILE SETTINGS -------------------

@Composable
fun ProfileScreen(
    currentUser: User?,
    posts: List<Post>,
    onEditProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onFollowersClick: (String) -> Unit,
    onPostClick: (Post) -> Unit,
    triggerToast: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBackground)
    ) {
        if (currentUser == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("प्रोफ़ाइल डेटा लोड हो रहा है...", color = BrandTextSecondary)
            }
        } else {
            // Profile details header view
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "@${currentUser.username}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandText,
                    modifier = Modifier.weight(1f)
                )

                // App info launcher icon (aur iska setting kahan hai jahan update jankari rheti hai)
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Launch settings updates",
                        tint = BrandAccentPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                // Profile Avatar and Statistics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(76.dp)) {
                        AsyncImage(
                            model = currentUser.avatarUrl,
                            contentDescription = "User primary Photo avatar",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(2.dp, BrandAccentPurple, CircleShape)
                        )
                        // Verified Blue badge status icon
                        if (currentUser.isVerified) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .align(Alignment.BottomEnd)
                                    .border(1.dp, BrandBackground, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Blue verification badge link",
                                    tint = Color(0xFF2196F3),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    // Statistics metrics
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "${posts.size}", color = BrandText, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text(text = "पोस्ट", color = BrandTextSecondary, fontSize = 11.sp)
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onFollowersClick("followers") }
                        ) {
                            Text(text = "${currentUser.followersCount}", color = BrandText, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text(text = "फॉलोअर्स 👥", color = BrandTextSecondary, fontSize = 11.sp)
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onFollowersClick("following") }
                        ) {
                            Text(text = "${currentUser.followingCount}", color = BrandText, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text(text = "फ़ॉलोइंग", color = BrandTextSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom dynamic credentials name + verification banner option
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = currentUser.name,
                        color = BrandText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (currentUser.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified Profile",
                            tint = Color(0xFF2196F3),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = currentUser.bio,
                    color = BrandTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Action buttons editable row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onEditProfileClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandContainer),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "एडिट प्रोफाइल (Edit Profile)", color = BrandText, fontSize = 11.sp)
                    }

                    Button(
                        onClick = onEditProfileClick, // Re-route verified to edit or setup directly or settings
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandActivePill),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "ब्लू टिक और सेटिंग्स ⚙️", color = BrandText, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // User posts visual grid representation
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                color = BrandBackground
            ) {
                if (posts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("आपकी कोई पोस्ट नहीं है। होम स्क्रीन से लोड करें या नई बनाएं!", color = BrandTextSecondary, textAlign = TextAlign.Center)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(posts) { post ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onPostClick(post) }
                            ) {
                                AsyncImage(
                                    model = post.contentUrl,
                                    contentDescription = "User visual post thumbnail entry",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- SCREEN: SYSTEM SETTINGS AND LIVE FEATURES UPDATE PORTAL -------------------
// "iska setting kahan hai jahan har feature aur update ke bare mein jankari aur har chij rahata hai"

@Composable
fun SettingsScreen(
    currentUser: User?,
    autoReplyEnabled: Boolean,
    onAutoReplyToggle: (Boolean) -> Unit,
    customQuickReply: String,
    onQuickReplyChange: (String) -> Unit,
    selectedTheme: String,
    onThemeSelect: (String) -> Unit,
    onToggleVerification: () -> Unit,
    onLogoutClick: () -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // App header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Go back", tint = BrandText)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Nexus सेटिंग्स और अपडेट सेंटर",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BrandText
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Premium Verified Blue Tick Management segment
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = BrandContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "",
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VIPं ब्लू टिक सत्यापन (Get Verified Badge)",
                        color = BrandText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Nexus HQ नेटवर्क पर अपनी प्रोफ़ाइल पर प्रतिष्ठित नीला सत्यापन बिल्ला चमकें। यह बिल्कुल मुफ़्त है!",
                    color = BrandTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onToggleVerification,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandActivePill),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (currentUser?.isVerified == true) "ब्लू टिक हटाएं (Remove Verification Badge)" else "मुफ़्त ब्लू टिक सक्रिय करें (Activate Blue Tick)",
                        color = BrandText,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Features Log - Jankari (हर फीचर और अपडेट के बारे में जानकारी)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = BrandContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "📢 ऐप फीचर्स और अपडेट्स लॉग (What's New in Nexus)",
                    color = BrandAccentPurple,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                HorizontalDivider(color = BrandBackground, modifier = Modifier.padding(vertical = 6.dp))

                val releaseNotes = listOf(
                    Triple("1. स्टोरीज मॉड्यूल (Ephemeral Stories Engine)", "आसानी से चौबीस घंटे की लाइव स्टोरी पब्लिश करें। दोस्तों की बिना देखी गई स्टोरीज़ गुलाबी बॉर्डर और देखी गई स्टोरीज़ धूसर बॉर्डर में आटोमेटिक सिंक होती हैं।", "v1.5.0"),
                    Triple("2. स्वाइपेबल रील्स वीडियो प्लेयर (Vertical Reels)", "वर्टिकल स्वाइप रील्स का आनंद लें! प्रत्येक रील पर दिल से रिएक्ट करें, कमेंट्स थ्रेड देखें व अनुकूलित साउंडट्रैक के साथ लूप मज़ा लें।", "v1.4.2"),
                    Triple("3. रियल-टाइम मैसेजिंग और चैट सेटिंग्स", "बेहद तेज़ मेसेंजर बॉक्स। किसी भी सेंडर से तुरंत संवाद शुरू करें। चैट सेटिंग्स में जाकर थीम बदलना, क्विक रिप्लाईज़ और हिस्ट्री क्लियर करना चुटकियों का काम है।", "v1.4.0"),
                    Triple("4. डायनामिक ब्लू टिक सत्यापन", "सिंगल क्लिक में VIP वैलिडेटेड नीला बैज प्रोफाइल पर लाएं! यह आपकी स्टोरीज़ व कमेंट सूचियों में भी दिखाई देगा।", "v1.3.0")
                )

                releaseNotes.forEach { (title, detail, version) ->
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(title, color = BrandText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(version, color = BrandAccentPurple, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(detail, color = BrandTextSecondary, fontSize = 11.sp, lineHeight = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // Live App Performance Parameters
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = BrandContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("⚙️ डेवलपर और परफॉरमेंस पैरामीटर्स", color = BrandText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("डेटाबेस स्टेटस (Database Status):", color = BrandTextSecondary, fontSize = 11.sp)
                    Text("सक्रिय (Room SQLite Connected)", color = Color.Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("लाइव सिंकिंग सर्विस (Live Sync Engine):", color = BrandTextSecondary, fontSize = 11.sp)
                    Text("कनेक्टेड (Websocket active)", color = Color.Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("सक्रिय थीम (Active Brand Aesthetic):", color = BrandTextSecondary, fontSize = 11.sp)
                    Text("Elegant Dark Edition", color = BrandAccentPurple, fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Logout System button
        Button(
            onClick = onLogoutClick,
            colors = ButtonDefaults.buttonColors(containerColor = BrandHeartRed.copy(0.2f)),
            border = BorderStroke(1.dp, BrandHeartRed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ExitToApp, contentDescription = "", tint = BrandHeartRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ऐप से लॉगआउट करें (Logout Nexus Account)", color = BrandHeartRed)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Nexus HQ v2.5.2 • Crafted with 💜 in Jetpack Compose",
            color = BrandTextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
