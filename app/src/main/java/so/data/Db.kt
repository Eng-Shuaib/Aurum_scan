package so.aurum.scan.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Survey(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val target: String,
    val sensorModel: String,
    val connectionType: String,
    val startTime: Long,
    val endTime: Long,
    val latitude: Double?,
    val longitude: Double?,
    val demo: Boolean,
    val baseline: Double,
    val noise: Double,
    val maxStrength: Double,
    val anomalies: Int,
    val notes: String = "",
    /** UNVERIFIED, CONFIRMED_GOLD or REJECTED. Only the user changes it, after a lab test. */
    val verification: String = "UNVERIFIED",
    val photoPath: String? = null,
)

@Entity(
    foreignKeys = [ForeignKey(
        entity = Survey::class, parentColumns = ["id"], childColumns = ["surveyId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("surveyId")],
)
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surveyId: Long = 0,
    val timestamp: Long,
    val raw: Double,
    val strength: Double,
    val depthM: Double?,
    val direction: String?,
    val confidence: Int?,
)

@Dao
interface SurveyDao {
    @Query("SELECT * FROM Survey ORDER BY startTime DESC")
    fun surveys(): Flow<List<Survey>>

    @Query("SELECT * FROM Measurement WHERE surveyId = :id ORDER BY timestamp")
    suspend fun measurements(id: Long): List<Measurement>

    @Query("SELECT DISTINCT surveyId FROM Measurement WHERE depthM >= :min AND depthM <= :max")
    suspend fun idsInDepth(min: Double, max: Double): List<Long>

    @Insert suspend fun insert(survey: Survey): Long
    @Insert suspend fun insert(rows: List<Measurement>)
    @Update suspend fun update(survey: Survey)
    @Delete suspend fun delete(survey: Survey)

    @Transaction
    suspend fun save(survey: Survey, rows: List<Measurement>) {
        val id = insert(survey)
        insert(rows.map { it.copy(surveyId = id) })
    }
}

@Database(entities = [Survey::class, Measurement::class], version = 1, exportSchema = false)
abstract class AurumDb : RoomDatabase() {
    abstract fun dao(): SurveyDao

    companion object {
        @Volatile private var db: AurumDb? = null
        fun get(context: Context): AurumDb = db ?: synchronized(this) {
            db ?: Room.databaseBuilder(context.applicationContext, AurumDb::class.java, "aurum.db")
                .build().also { db = it }
        }
    }
}
