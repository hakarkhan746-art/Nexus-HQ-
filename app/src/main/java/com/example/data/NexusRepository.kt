package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NexusRepository(private val database: NexusDatabase) {
    private val userDao = database.userDao()
    private val postDao = database.postDao()
    private val storyDao = database.storyDao()
    private val messageDao = database.messageDao()
    private val notificationDao = database.notificationDao()

    val loggedInUser: Flow<User?> = userDao.getLoggedInUser()
    val feedPosts: Flow<List<Post>> = postDao.getFeedPosts()
    val reels: Flow<List<Post>> = postDao.getReels()
    val allStories: Flow<List<Story>> = storyDao.getAllStories()
    val allMessages: Flow<List<Message>> = messageDao.getAllMessages()
    val allNotifications: Flow<List<Notification>> = notificationDao.getAllNotifications()

    fun getPostsByUsername(username: String): Flow<List<Post>> {
        return postDao.getPostsByUsername(username)
    }

    suspend fun insertPost(post: Post) = withContext(Dispatchers.IO) {
        postDao.insertPost(post)
    }

    suspend fun updatePost(post: Post) = withContext(Dispatchers.IO) {
        postDao.updatePost(post)
    }

    suspend fun insertStory(story: Story) = withContext(Dispatchers.IO) {
        storyDao.insertStory(story)
    }

    suspend fun insertMessage(message: Message) = withContext(Dispatchers.IO) {
        messageDao.insertMessage(message)
    }

    suspend fun insertNotification(notification: Notification) = withContext(Dispatchers.IO) {
        notificationDao.insertNotification(notification)
    }

    suspend fun signUpOrLogin(username: String, name: String, bio: String, avatarUrl: String): User = withContext(Dispatchers.IO) {
        userDao.logoutAllUsers()
        val existing = userDao.getUserById(username)
        val user = if (existing != null) {
            existing.copy(name = name, bio = bio, avatarUrl = avatarUrl, isLoggedIn = true)
        } else {
            User(
                id = username,
                name = name,
                username = username,
                bio = bio,
                avatarUrl = avatarUrl.ifEmpty { "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150" },
                postsCount = 0,
                followersCount = 150,
                followingCount = 120,
                isLoggedIn = true
            )
        }
        userDao.insertUser(user)
        user
    }

    suspend fun updateProfile(username: String, name: String, bio: String, avatarUrl: String, isVerified: Boolean) = withContext(Dispatchers.IO) {
        val current = userDao.getUserById(username)
        if (current != null) {
            val updated = current.copy(name = name, bio = bio, avatarUrl = avatarUrl, isVerified = isVerified)
            userDao.updateUser(updated)
        }
    }

    suspend fun markStoryAsViewed(storyId: Int) = withContext(Dispatchers.IO) {
        storyDao.markAsViewed(storyId)
    }

    suspend fun toggleLikePost(post: Post) = withContext(Dispatchers.IO) {
        val newLikesCount = if (post.isLikedByMe) post.likesCount - 1 else post.likesCount + 1
        val updatedPost = post.copy(
            isLikedByMe = !post.isLikedByMe,
            likesCount = maxOf(0, newLikesCount)
        )
        postDao.updatePost(updatedPost)

        if (updatedPost.isLikedByMe) {
            // Trigger a quick notification
            insertNotification(
                Notification(
                    title = "नई पसंद (New Like)",
                    description = "@rajesh_nexus ने आपकी पोस्ट को पसंद किया।",
                    type = "like",
                    userAvatar = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"
                )
            )
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        userDao.logoutAllUsers()
    }

    suspend fun prepopulateIfNeeded() = withContext(Dispatchers.IO) {
        if (userDao.getUsersCount() == 0) {
            // 1. Insert original default logged-in user
            val defaultUser = User(
                id = "rajesh_nexus",
                name = "राजेश कुमार",
                username = "rajesh_nexus",
                bio = "क्रिएटिव डायरेक्टर | लाइव द मोमेंट 💫 | Nexus HQ",
                avatarUrl = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150",
                postsCount = 3,
                followersCount = 1240,
                followingCount = 482,
                isLoggedIn = true,
                isVerified = true
            )
            userDao.insertUser(defaultUser)

            // Insert other users for comments, follows, messages
            userDao.insertUser(User("tanya_vibes", "तन्या सक्सेना", "tanya_vibes", "Digital wanderer 📸", "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"))
            userDao.insertUser(User("kabir_travels", "कबीर मल्होत्रा", "kabir_travels", "सफर जिंदगी का.. 🏔️🎒", "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"))
            userDao.insertUser(User("priya_creations", "प्रिया शर्मा", "priya_creations", "Artist & Designer🎨🖌️", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150"))
            userDao.insertUser(User("aarav_nexus", "आरव पटेल", "aarav_nexus", "Tech Geek & Foodie 🚀🍕", "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150"))

            // 2. Insert Feed Posts (isReel = false)
            postDao.insertPost(Post(
                username = "kabir_travels",
                userAvatar = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150",
                contentUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800",
                contentType = "image",
                caption = "हिमाचल की वादियों में खो गया.. अद्भुत नजारा सुबह का! ⛰️🌤️ #nature #himachal #travelstories",
                likesCount = 340,
                commentsCount = 28,
                isLikedByMe = false
            ))

            postDao.insertPost(Post(
                username = "priya_creations",
                userAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150",
                contentUrl = "https://images.unsplash.com/photo-1499750310107-5fef28a66643?w=800",
                contentType = "image",
                caption = "आज सुबह का स्टूडियो कॉर्नर। नया आर्टवर्क जल्द ही आ रहा है! 🎨🖌️ #artlife #workspace #creative_nexus",
                likesCount = 189,
                commentsCount = 14,
                isLikedByMe = true
            ))

            postDao.insertPost(Post(
                username = "tanya_vibes",
                userAvatar = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150",
                contentUrl = "https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=800",
                contentType = "image",
                caption = "कॉफी, कुछ विचार और शांत शाम.. ☕🍂 क्या आपके पास भी आज का कोई खास पल था? #coffeetime #chillvibes #nexus",
                likesCount = 512,
                commentsCount = 42,
                isLikedByMe = false
            ))

            // Rajesh's own posts (so his profile is rich immediately)
            postDao.insertPost(Post(
                username = "rajesh_nexus",
                userAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150",
                contentUrl = "https://images.unsplash.com/photo-1515621061946-eff1c2a352bd?w=800",
                contentType = "image",
                caption = "भविष्य की ओर.. साइबरपंक वाइब्स आज की नाइट वॉक पर! 🌆⚡ #nexus_hq #future #nightrun",
                likesCount = 89,
                commentsCount = 8,
                isLikedByMe = false
            ))

            postDao.insertPost(Post(
                username = "rajesh_nexus",
                userAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150",
                contentUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800",
                contentType = "image",
                caption = "सर्द हवाओं के शिखर पर! माउंट आबू की शानदार ट्रेकिंग यादें। 🎒🧗‍♂️ #treklife #mountains",
                likesCount = 142,
                commentsCount = 16,
                isLikedByMe = true
            ))

            // 3. Insert Reels (isReel = true)
            // Reels are designed with beautiful vertical visuals (simulate cinematic posts)
            postDao.insertPost(Post(
                username = "aarav_nexus",
                userAvatar = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150",
                contentUrl = "https://images.unsplash.com/photo-1492562080023-ab3db95bfbce?w=800",
                contentType = "video",
                isReel = true,
                caption = "तेज बारिश में मुंबई की रातें.. 🌧️🚗 संगीत और ये नजारा मन मोह लेता है! #reelsindia #mumbairains #neonlights #vibes",
                likesCount = 20500,
                commentsCount = 1205,
                isLikedByMe = false,
                audioTrack = "Rimjhim Gire Sawan - Retro Remix"
            ))

            postDao.insertPost(Post(
                username = "tanya_vibes",
                userAvatar = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150",
                contentUrl = "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=800",
                contentType = "video",
                isReel = true,
                caption = "सुबह की रोशनी और सुकून.. सूर्योदय योग का जादू! 🧘‍♀️🌅 #spiritualjourney #yoga #morningroutine",
                likesCount = 4590,
                commentsCount = 290,
                isLikedByMe = true,
                audioTrack = "Relaxing Flute Meditations"
            ))

            postDao.insertPost(Post(
                username = "kabir_travels",
                userAvatar = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150",
                contentUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800",
                contentType = "video",
                isReel = true,
                caption = "लद्दाख में बाइक राइडिंग का सपना हुआ पूरा! 🏍️🏔️ यह रूट हर ट्रैवलर का सपना है। #ladakhride #bulletlovers #adventure",
                likesCount = 68400,
                commentsCount = 3450,
                isLikedByMe = false,
                audioTrack = "High on Life - Travel Mix"
            ))

            // 4. Insert Ephemeral Stories
            storyDao.insertStory(Story(
                username = "priya_creations",
                userAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150",
                contentUrl = "https://images.unsplash.com/photo-1499750310107-5fef28a66643?w=800",
                textContent = "नया स्टूडियो सेटअप पूरा हुआ! ✨",
                isViewed = false
            ))

            storyDao.insertStory(Story(
                username = "tanya_vibes",
                userAvatar = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150",
                contentUrl = "https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=800",
                textContent = "स्वादिष्ट संडे ब्रंच ☕🥐",
                isViewed = false
            ))

            storyDao.insertStory(Story(
                username = "kabir_travels",
                userAvatar = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150",
                contentUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800",
                textContent = "रास्ते बुला रहे हैं... 🏔️🎒",
                isViewed = true
            ))

            // 5. Insert Message history
            messageDao.insertMessage(Message(
                senderId = "tanya_vibes",
                senderName = "तन्या सक्सेना",
                senderAvatar = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150",
                text = "नमस्ते राजेश! क्या आपने नया डिज़ाइन पूरा कर लिया?",
                isReceived = true
            ))
            messageDao.insertMessage(Message(
                senderId = "rajesh_nexus",
                senderName = "राजेश कुमार",
                senderAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150",
                text = "हाँ तन्या! मैंने अभी हमारी फ़ीड पोस्ट्स का लेआउट पूरा किया है।",
                isReceived = false
            ))
            messageDao.insertMessage(Message(
                senderId = "tanya_vibes",
                senderName = "तन्या सक्सेना",
                senderAvatar = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150",
                text = "यह तो कमाल है! मैं बहुत उत्साहित हूँ इसे देखने के लिए! 🤩",
                isReceived = true
            ))

            // 6. Insert Notifications
            notificationDao.insertNotification(Notification(
                title = "तन्या सक्सेना (@tanya_vibes)",
                description = "ने आपकी फोटो 'भविष्य की ओर' को पसंद किया। ❤️",
                type = "like",
                userAvatar = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150"
            ))

            notificationDao.insertNotification(Notification(
                title = "कबीर मल्होत्रा (@kabir_travels)",
                description = "ने आप पर कमेंट किया: \"भाई बेहद शानदार क्लिक! ट्रेकिंग का मज़ा आ गया।\" 💬",
                type = "comment",
                userAvatar = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150"
            ))

            notificationDao.insertNotification(Notification(
                title = "प्रिया शर्मा (@priya_creations)",
                description = "ने आपको फॉलो करना शुरू किया। अब आप जुड़े हुए हैं। ✨",
                type = "follow",
                userAvatar = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150"
            ))
        }
    }
}
