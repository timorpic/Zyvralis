package cool.swise.zyvralis.data.repository

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One profile inside an exported backup file. */
@Serializable
internal data class ProfileBackupEntry(
    val name: String,
    val type: String,
    val location: String,
    val content: String,
    val override: String? = null,
    val autoUpdateHours: Int? = null,
    val ageSecretKey: String? = null
)

@Serializable
internal data class ProfileBackupFile(
    val version: Int = 1,
    val profiles: List<ProfileBackupEntry>
)

internal fun encodeProfileBackup(entries: List<ProfileBackupEntry>): String =
    Json.encodeToString(ProfileBackupFile.serializer(), ProfileBackupFile(profiles = entries))

internal fun decodeProfileBackup(text: String): List<ProfileBackupEntry> =
    Json.decodeFromString(ProfileBackupFile.serializer(), text).profiles
