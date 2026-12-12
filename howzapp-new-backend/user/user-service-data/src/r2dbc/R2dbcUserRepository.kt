package com.techullurgy.howzapp.server.user.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.bindNullable
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.stringOrNull
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import com.techullurgy.howzapp.server.user.domain.model.Audience
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import com.techullurgy.howzapp.server.user.domain.model.User
import com.techullurgy.howzapp.server.user.domain.port.UserRepository
import io.r2dbc.spi.Readable
import kotlinx.coroutines.flow.toList
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.awaitOneOrNull
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository

@Repository
class R2dbcUserRepository(private val db: DatabaseClient) : UserRepository {

    override suspend fun findById(userId: UserId): User? =
        db.sql("$SELECT WHERE user_id = :userId").bind("userId", userId.value).map(::toUser).awaitOneOrNull()

    override suspend fun findByIds(userIds: Collection<UserId>): List<User> {
        if (userIds.isEmpty()) return emptyList()
        return db.sql("$SELECT WHERE user_id IN (:userIds)")
            .bind("userIds", userIds.map(UserId::value).distinct())
            .map(::toUser)
            .flow()
            .toList()
    }

    override suspend fun findByPhone(phone: String): User? =
        db.sql("$SELECT WHERE phone = :phone").bind("phone", phone).map(::toUser).awaitOneOrNull()

    /** ON CONFLICT DO NOTHING (no target: either the id or the phone may clash) makes redelivered events harmless. */
    override suspend fun insertIfAbsent(user: User): Boolean = db.sql(
        """
        INSERT INTO users (user_id, phone, display_name, about, avatar_url,
                           privacy_last_seen, privacy_profile_photo, privacy_about, created_at, updated_at)
        VALUES (:userId, :phone, :displayName, :about, :avatarUrl,
                :lastSeen, :profilePhoto, :aboutAudience, :createdAt, :updatedAt)
        ON CONFLICT DO NOTHING
        """.trimIndent(),
    )
        .bind("userId", user.userId.value)
        .bind("phone", user.phone)
        .bindProfileAndPrivacy(user)
        .bind("createdAt", user.createdAt.toDb())
        .fetch().awaitRowsUpdated() == 1L

    override suspend fun update(user: User) {
        db.sql(
            """
            UPDATE users SET display_name = :displayName, about = :about, avatar_url = :avatarUrl,
                             privacy_last_seen = :lastSeen, privacy_profile_photo = :profilePhoto,
                             privacy_about = :aboutAudience, updated_at = :updatedAt
            WHERE user_id = :userId
            """.trimIndent(),
        )
            .bind("userId", user.userId.value)
            .bindProfileAndPrivacy(user)
            .await()
    }

    private fun DatabaseClient.GenericExecuteSpec.bindProfileAndPrivacy(user: User) = this
        .bindNullable("displayName", user.displayName)
        .bindNullable("about", user.about)
        .bindNullable("avatarUrl", user.avatarUrl)
        .bind("lastSeen", user.privacy.lastSeen.name)
        .bind("profilePhoto", user.privacy.profilePhoto.name)
        .bind("aboutAudience", user.privacy.about.name)
        .bind("updatedAt", user.updatedAt.toDb())

    private fun toUser(row: Readable) = User(
        userId = UserId(row.string("user_id")),
        phone = row.string("phone"),
        displayName = row.stringOrNull("display_name"),
        about = row.stringOrNull("about"),
        avatarUrl = row.stringOrNull("avatar_url"),
        privacy = PrivacySettings(
            lastSeen = Audience.valueOf(row.string("privacy_last_seen")),
            profilePhoto = Audience.valueOf(row.string("privacy_profile_photo")),
            about = Audience.valueOf(row.string("privacy_about")),
        ),
        createdAt = row.instant("created_at"),
        updatedAt = row.instant("updated_at"),
    )

    private companion object {
        const val SELECT = """SELECT user_id, phone, display_name, about, avatar_url, privacy_last_seen,
            privacy_profile_photo, privacy_about, created_at, updated_at FROM users"""
    }
}
