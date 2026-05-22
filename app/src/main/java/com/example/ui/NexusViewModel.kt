package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NexusViewModel(application: Application) : AndroidViewModel(application) {
    private val database = NexusDatabase.getDatabase(application)
    private val repository = NexusRepository(database)

    val currentUser: StateFlow<User?> = repository.loggedInUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val feedPosts: StateFlow<List<Post>> = repository.feedPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reels: StateFlow<List<Post>> = repository.reels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStories: StateFlow<List<Story>> = repository.allStories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMessages: StateFlow<List<Message>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<Notification>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Prepopulate data if first launch
        viewModelScope.launch {
            repository.prepopulateIfNeeded()
        }
    }

    // Actions
    fun toggleLikePost(post: Post) {
        viewModelScope.launch {
            repository.toggleLikePost(post)
        }
    }

    fun addNewPost(imageUrl: String, caption: String, isReel: Boolean = false) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val newPost = Post(
                username = user.username,
                userAvatar = user.avatarUrl,
                contentUrl = imageUrl.ifEmpty { "https://images.unsplash.com/photo-1515621061946-eff1c2a352bd?w=800" },
                contentType = if (isReel) "video" else "image",
                isReel = isReel,
                caption = caption,
                likesCount = 0,
                commentsCount = 0,
                isLikedByMe = false,
                audioTrack = if (isReel) "Original Audio - ${user.name}" else "Original Audio - Nexus HQ"
            )
            repository.insertPost(newPost)

            // Trigger a nice success notification
            repository.insertNotification(
                Notification(
                    title = "सिस्टम अपडेट (System Update)",
                    description = "आपकी नई ${if (isReel) "रील" else "पोस्ट"} सफलतापूर्वक सेव हो गई है! 🎉",
                    type = "mention",
                    userAvatar = user.avatarUrl
                )
            )
        }
    }

    fun addNewStory(imageUrl: String, textContent: String) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val newStory = Story(
                username = user.username,
                userAvatar = user.avatarUrl,
                contentUrl = imageUrl.ifEmpty { "https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=800" },
                textContent = textContent,
                isViewed = false
            )
            repository.insertStory(newStory)

            repository.insertNotification(
                Notification(
                    title = "स्टोरी अपडेट (Story Update)",
                    description = "आपकी लाइव स्टोरी सफलतापूर्वक पब्लिश की गई। 💫",
                    type = "status",
                    userAvatar = user.avatarUrl
                )
            )
        }
    }

    fun sendChatMessage(text: String, recipientUsername: String = "tanya_vibes") {
        if (text.trim().isEmpty()) return
        
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val userMsg = Message(
                senderId = user.username,
                senderName = user.name,
                senderAvatar = user.avatarUrl,
                text = text,
                isReceived = false
            )
            repository.insertMessage(userMsg)

            // Real-time reply simulation: Wait 1.5 seconds and trigger reply with notification!
            delay(1500)
            
            val recipientAvatar = when (recipientUsername) {
                "tanya_vibes" -> "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"
                "kabir_travels" -> "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"
                "priya_creations" -> "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150"
                else -> "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150"
            }
            val recipientName = when (recipientUsername) {
                "tanya_vibes" -> "तन्या सक्सेना"
                "kabir_travels" -> "कबीर मल्होत्रा"
                "priya_creations" -> "प्रिया शर्मा"
                else -> "आरव पटेल"
            }

            val simulatedReplyText = getSmartSimulatedReply(text, recipientName)
            val replyMsg = Message(
                senderId = recipientUsername,
                senderName = recipientName,
                senderAvatar = recipientAvatar,
                text = simulatedReplyText,
                isReceived = true
            )
            repository.insertMessage(replyMsg)

            // Trigger Real-time push notification alert immediately
            repository.insertNotification(
                Notification(
                    title = "$recipientName (@$recipientUsername)",
                    description = "ने आपको मैसेज भेजा: \"$simulatedReplyText\" 💬",
                    type = "mention",
                    userAvatar = recipientAvatar
                )
            )
        }
    }

    private fun getSmartSimulatedReply(userMessage: String, name: String): String {
        val lower = userMessage.lowercase()
        return when {
            lower.contains("hello") || lower.contains("hi") || lower.contains("नमस्ते") || lower.contains("हे") -> {
                "नमस्ते राजेश! कैसे हो आप? Nexus HQ ऐप पर आपका डिज़ाइन वाकई बहुत सुंदर दिख रहा है! ✨"
            }
            lower.contains("vibe") || lower.contains("रील") || lower.contains("post") || lower.contains("पोस्ट") -> {
                "बिलकुल! मैं अभी अपनी अगली रील का नया वीडियो एडिट कर रही हूँ। आप भी शेयर करें!"
            }
            lower.contains("travel") || lower.contains("यात्रा") || lower.contains("घूम") -> {
                "लद्दाख ट्रिप बहुत गजब की थी! अगली बार साथ चलेंगे। 🏔️🚴‍♂️"
            }
            else -> {
                "यह बहुत बढ़िया है! रियल-टाइम मैसेजिंग और लोकल स्टोरेज दोनों यहाँ बहुत तेजी से काम कर रहे हैं। Nexus HQ रॉक कर रहा है! 🚀🔥"
            }
        }
    }

    fun updateProfile(name: String, bio: String, avatarUrl: String, isVerified: Boolean) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            repository.updateProfile(user.username, name, bio, avatarUrl, isVerified)
        }
    }

    fun handleSignUpOrLogin(username: String, name: String, bio: String, avatarUrl: String) {
        viewModelScope.launch {
            val cleanedUsername = username.trim().replace("@", "").lowercase()
            if (cleanedUsername.isNotEmpty()) {
                repository.signUpOrLogin(cleanedUsername, name, bio, avatarUrl)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }
    
    fun markStoryAsViewed(id: Int) {
        viewModelScope.launch {
            repository.markStoryAsViewed(id)
        }
    }
}
