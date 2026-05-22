package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String, // username as unique id or unique id string
    val name: String,
    val username: String,
    val bio: String,
    val avatarUrl: String,
    val postsCount: Int = 0,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val isLoggedIn: Boolean = false,
    val isVerified: Boolean = false
)

@Entity(tableName = "posts")
data class Post(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val userAvatar: String,
    val contentUrl: String,
    val contentType: String, // "image" or "video" (Reels use "video", Feed posts use "image" or "video")
    val isReel: Boolean = false, // True if displayed on vertical Swipe Reels
    val caption: String,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val audioTrack: String = "Original Audio - Nexus HQ"
)

@Entity(tableName = "stories")
data class Story(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val userAvatar: String,
    val contentUrl: String,
    val textContent: String = "",
    val isViewed: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderId: String, // sender username
    val senderName: String,
    val senderAvatar: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isReceived: Boolean = false // If true, sent by other mock contacts; false if typed by user
)

@Entity(tableName = "notifications")
data class Notification(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val type: String, // "like", "comment", "follow", "mention"
    val timestamp: Long = System.currentTimeMillis(),
    val userAvatar: String = "",
    val actionUrl: String = ""
)
