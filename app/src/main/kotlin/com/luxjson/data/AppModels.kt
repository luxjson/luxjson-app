package com.luxjson.data

import org.json.JSONObject

data class AppSettings(
    val themeMode: String = "system",
    val language: String = "en",
    val materialYou: Boolean = false,
    val amoledMode: Boolean = false,
    val accent: String = "blue",
    val navigationStyle: String = "classic",
    val density: String = "comfortable",
    val animations: Boolean = true,
    val githubUsername: String = "luxjson",
)

data class AuthSession(
    val token: String,
    val role: String,
    val id: Long? = null,
    val name: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val registrationNumber: String = ""
)

data class GithubProfile(
    val name: String,
    val username: String,
    val avatarUrl: String,
    val bio: String,
    val publicRepos: Int,
    val followers: Int,
    val following: Int,
    val htmlUrl: String
)

data class Project(
    val id: Long,
    val name: String,
    val description: String,
    val language: String,
    val stars: Int,
    val forks: Int,
    val openIssues: Int,
    val avatarUrl: String,
    val htmlUrl: String,
    val updatedAt: String,
    val homepage: String = "",
    val topics: List<String> = emptyList(),
    val pushedAt: String = ""
)

data class BlogPost(
    val id: Long,
    val slug: String,
    val title: String,
    val excerpt: String,
    val content: String,
    val coverUrl: String,
    val publishedAt: String,
    val views: Int,
    val published: Boolean,
    val createdAt: String = ""
)

data class CommunityPost(
    val id: Long,
    val authorId: Long?,
    val authorName: String,
    val registrationNumber: String,
    val isAdmin: Boolean,
    val content: String,
    val createdAt: String,
    val likes: Int,
    val likedByMe: Boolean,
    val canDelete: Boolean,
    val reportReason: String = ""
)

data class CommunityLikeResult(
    val liked: Boolean?,
    val likesCount: Int?
) {
    companion object {
        fun fromResponse(response: JSONObject): CommunityLikeResult {
            val payload = response.optJSONObject("posts")
                ?: response.optJSONObject("post")
                ?: response.optJSONObject("user")
                ?: response.optJSONObject("data")
                ?: response
            val liked = if (payload.has("liked") && !payload.isNull("liked")) {
                payload.optBoolean("liked")
            } else null
            val likesCount = if (payload.has("likes_count") && !payload.isNull("likes_count")) {
                payload.optInt("likes_count").takeIf { it >= 0 }
            } else null
            return CommunityLikeResult(liked = liked, likesCount = likesCount)
        }
    }
}

fun CommunityPost.withLikeResult(result: CommunityLikeResult): CommunityPost = copy(
    likedByMe = result.liked ?: likedByMe,
    likes = result.likesCount ?: likes
)

data class ServerRouteStatus(
    val method: String,
    val endpoint: String,
    val status: String,
    val code: Int?,
    val latencyMs: Long?,
    val detail: String = ""
)

data class AdminStats(
    val posts: Int = 0,
    val published: Int = 0,
    val views: Long = 0
)

data class ReportedPost(
    val id: Long,
    val reportId: Long,
    val content: String,
    val authorName: String,
    val registrationNumber: String,
    val isAdminPost: Boolean,
    val createdAt: String,
    val reportReason: String,
    val reporterName: String,
    val reportedAt: String
)
data class AppUpdate(
    val version: String,
    val name: String,
    val assetUrl: String,
    val assetName: String,
    val assetSize: Long,
    val sha256: String,
    val releaseNotes: String
)

data class AppUiState(
    val session: AuthSession? = null,
    val update: AppUpdate? = null,
    val checkingUpdate: Boolean = false,
    val updateCheckMessage: String? = null,
    val downloadingUpdate: Boolean = false,
    val updateDownloadProgress: Int = 0,
    val downloadedUpdatePath: String? = null,
    val updateError: String? = null,
    val profile: GithubProfile? = null,
    val projects: List<Project> = emptyList(),
    val blogPosts: List<BlogPost> = emptyList(),
    val communityPosts: List<CommunityPost> = emptyList(),
    val userPosts: List<CommunityPost> = emptyList(),
    val loadingUserPosts: Boolean = false,
    val userPostsError: String? = null,
    val adminStats: AdminStats = AdminStats(),
    val adminPosts: List<BlogPost> = emptyList(),
    val reportedPosts: List<ReportedPost> = emptyList(),
    val loadingAdmin: Boolean = false,
    val loadingReports: Boolean = false,
    val loadingProjects: Boolean = false,
    val loadingHome: Boolean = false,
    val loadingBlog: Boolean = false,
    val loadingCommunity: Boolean = false,
    val serverOnline: Boolean? = null,
    val serverLatencyMs: Long? = null,
    val serverRoutes: List<ServerRouteStatus> = emptyList(),
    val lastError: String? = null
)
