package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.BookingRequest
import com.example.model.BookingStatus
import com.example.model.CampusSpace
import com.example.model.DayOption
import com.example.model.EquipmentItem
import com.example.model.PriorityType
import com.example.model.RequesterRole
import com.example.model.SpaceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "campus_spaces")
data class CampusSpaceEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val building: String,
    val type: String,
    val capacity: Int,
    val equipmentCsv: String,
    val openMinutes: Int,
    val closeMinutes: Int
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val requesterName: String,
    val requesterRole: String,
    val spaceId: String,
    val requestedSpaceType: String,
    val dayOfWeek: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val attendeeCount: Int,
    val requiredEquipmentCsv: String,
    val priority: String,
    val status: String,
    val matchScore: Int,
    val scoreSummary: String,
    val conflictReason: String?,
    val createdAt: Long
)

@Entity(tableName = "analytics_meta")
data class AnalyticsMetaEntity(
    @PrimaryKey val id: Int = 1,
    val conflictsResolvedCount: Int
)

@Dao
interface CampusDao {
    @Query("SELECT * FROM campus_spaces ORDER BY code ASC")
    fun observeSpaces(): Flow<List<CampusSpaceEntity>>

    @Query("SELECT COUNT(*) FROM campus_spaces")
    suspend fun spaceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpaces(spaces: List<CampusSpaceEntity>)

    @Query("SELECT * FROM bookings ORDER BY createdAt DESC")
    fun observeBookings(): Flow<List<BookingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooking(booking: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<BookingEntity>)

    @Query("DELETE FROM bookings WHERE id = :id")
    suspend fun deleteBookingById(id: String)

    @Query("DELETE FROM bookings")
    suspend fun clearAllBookings()

    @Query("SELECT conflictsResolvedCount FROM analytics_meta WHERE id = 1")
    fun observeConflictsResolved(): Flow<Int?>

    @Query("SELECT conflictsResolvedCount FROM analytics_meta WHERE id = 1")
    suspend fun getConflictsResolved(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: AnalyticsMetaEntity)
}

@Database(
    entities = [CampusSpaceEntity::class, BookingEntity::class, AnalyticsMetaEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CampusDatabase : RoomDatabase() {
    abstract fun campusDao(): CampusDao

    companion object {
        @Volatile
        private var INSTANCE: CampusDatabase? = null

        fun getInstance(context: Context): CampusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CampusDatabase::class.java,
                    "campusslot_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class CampusRepository(private val dao: CampusDao) {

    val spaces: Flow<List<CampusSpace>> = dao.observeSpaces().map { list ->
        list.map { it.toDomain() }
    }

    val bookings: Flow<List<BookingRequest>> = dao.observeBookings().map { list ->
        list.map { it.toDomain() }
    }

    val conflictsResolvedCount: Flow<Int> = dao.observeConflictsResolved().map { it ?: 1 }

    suspend fun ensureSeeded() {
        if (dao.spaceCount() == 0) {
            dao.insertSpaces(CampusSampleData.initialSpaces.map { it.toEntity() })
            dao.insertBookings(CampusSampleData.initialBookings.mapIndexed { index, b ->
                b.copy(createdAt = System.currentTimeMillis() - (index * 60_000L)).toEntity()
            })
            dao.upsertMeta(AnalyticsMetaEntity(id = 1, conflictsResolvedCount = 2))
        }
    }

    suspend fun resetToSampleData() {
        dao.clearAllBookings()
        dao.insertSpaces(CampusSampleData.initialSpaces.map { it.toEntity() })
        dao.insertBookings(CampusSampleData.initialBookings.mapIndexed { index, b ->
            b.copy(createdAt = System.currentTimeMillis() - (index * 60_000L)).toEntity()
        })
        dao.upsertMeta(AnalyticsMetaEntity(id = 1, conflictsResolvedCount = 2))
    }

    suspend fun saveBooking(booking: BookingRequest) {
        dao.upsertBooking(booking.toEntity())
    }

    suspend fun deleteBooking(id: String) {
        dao.deleteBookingById(id)
    }

    suspend fun incrementConflictsResolved(by: Int = 1) {
        val current = dao.getConflictsResolved() ?: 0
        dao.upsertMeta(AnalyticsMetaEntity(id = 1, conflictsResolvedCount = current + by))
    }
}

private fun CampusSpaceEntity.toDomain(): CampusSpace = CampusSpace(
    id = id,
    code = code,
    name = name,
    building = building,
    type = SpaceType.valueOf(type),
    capacity = capacity,
    equipment = equipmentCsv.split(",")
        .filter { it.isNotBlank() }
        .mapNotNull { runCatching { EquipmentItem.valueOf(it) }.getOrNull() }
        .toSet(),
    openMinutes = openMinutes,
    closeMinutes = closeMinutes
)

private fun CampusSpace.toEntity(): CampusSpaceEntity = CampusSpaceEntity(
    id = id,
    code = code,
    name = name,
    building = building,
    type = type.name,
    capacity = capacity,
    equipmentCsv = equipment.joinToString(",") { it.name },
    openMinutes = openMinutes,
    closeMinutes = closeMinutes
)

private fun BookingEntity.toDomain(): BookingRequest = BookingRequest(
    id = id,
    title = title,
    requesterName = requesterName,
    requesterRole = RequesterRole.valueOf(requesterRole),
    spaceId = spaceId,
    requestedSpaceType = SpaceType.valueOf(requestedSpaceType),
    dayOfWeek = DayOption.valueOf(dayOfWeek),
    startMinutes = startMinutes,
    endMinutes = endMinutes,
    attendeeCount = attendeeCount,
    requiredEquipment = requiredEquipmentCsv.split(",")
        .filter { it.isNotBlank() }
        .mapNotNull { runCatching { EquipmentItem.valueOf(it) }.getOrNull() }
        .toSet(),
    priority = PriorityType.valueOf(priority),
    status = BookingStatus.valueOf(status),
    matchScore = matchScore,
    scoreSummary = scoreSummary,
    conflictReason = conflictReason,
    createdAt = createdAt
)

private fun BookingRequest.toEntity(): BookingEntity = BookingEntity(
    id = id,
    title = title,
    requesterName = requesterName,
    requesterRole = requesterRole.name,
    spaceId = spaceId,
    requestedSpaceType = requestedSpaceType.name,
    dayOfWeek = dayOfWeek.name,
    startMinutes = startMinutes,
    endMinutes = endMinutes,
    attendeeCount = attendeeCount,
    requiredEquipmentCsv = requiredEquipment.joinToString(",") { it.name },
    priority = priority.name,
    status = status.name,
    matchScore = matchScore,
    scoreSummary = scoreSummary,
    conflictReason = conflictReason,
    createdAt = createdAt
)
