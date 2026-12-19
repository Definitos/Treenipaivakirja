package fi.ville.treenipaivakirja.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** Liike, esim. "Penkkipunnerrus". */
@Entity(tableName = "exercises", indices = [Index(value = ["name"], unique = true)])
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String? = null          // pysyvä muistiinpano, esim. "penkin korkeus 4"
)

/** Yksi sarja: tietty liike, päivä, toistot ja kilot. */
@Entity(
    tableName = "sets",
    foreignKeys = [ForeignKey(
        entity = Exercise::class,
        parentColumns = ["id"],
        childColumns = ["exerciseId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("exerciseId"), Index("epochDay")]
)
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val epochDay: Long,          // LocalDate.toEpochDay()
    val reps: Int,
    val weight: Double,
    val createdAt: Long = System.currentTimeMillis(),
    /** Lämmittelysarja: ei lasketa tavoitteisiin, ennätyksiin eikä tilastoihin. */
    @ColumnInfo(defaultValue = "0") val warmup: Boolean = false
)

/** Päivän treenikerta: aloitus- ja lopetusaika (kokonaiskestoa varten). */
@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey val epochDay: Long,
    val startedAt: Long,
    val endedAt: Long? = null
)

/** Liikkeen paras tulos ennen annettua päivää (ennätysten tunnistukseen). */
data class ExerciseBest(val exerciseId: Long, val maxWeight: Double, val maxE1rm: Double)

/** Treeniohjelma kirjastossa, esim. "Yläkroppa 1". */
@Entity(tableName = "templates")
data class Template(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

/** Ohjelman liike tavoitteineen. */
@Entity(
    tableName = "template_exercises",
    foreignKeys = [
        ForeignKey(entity = Template::class, parentColumns = ["id"], childColumns = ["templateId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("templateId"), Index("exerciseId")]
)
data class TemplateExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val exerciseId: Long,
    val position: Int,
    val targetSets: Int,
    val targetReps: Int,                                   // toistohaarukan alaraja (tai kiinteä)
    @ColumnInfo(defaultValue = "0") val targetRepsMax: Int = 0, // yläraja, 0 = ei haarukkaa
    @ColumnInfo(defaultValue = "0") val toFailure: Boolean = false // tavoite: uupumukseen asti
)

/** Päivälle suunniteltu/kirjattu liike (järjestys + tavoite). */
@Entity(
    tableName = "day_exercises",
    foreignKeys = [ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["epochDay", "exerciseId"], unique = true), Index("exerciseId")]
)
data class DayExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val exerciseId: Long,
    val position: Int,
    val targetSets: Int,
    val targetReps: Int,                                   // toistohaarukan alaraja (tai kiinteä)
    @ColumnInfo(defaultValue = "0") val targetRepsMax: Int = 0, // yläraja, 0 = ei haarukkaa
    @ColumnInfo(defaultValue = "0") val toFailure: Boolean = false // tavoite: uupumukseen asti
)

/** Kirjattu ruoka. Ravintoarvot tallennetaan kirjaushetken kopiona (per 100 g), joten kirjaus ei muutu lähteen mukana. */
@Entity(tableName = "food_entries", indices = [Index("epochDay")])
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val meal: Int,                // 0-pohjainen aterian numero
    val name: String,
    val grams: Double,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double,
    val fineliId: Int? = null,    // null = oma ruoka
    val createdAt: Long = System.currentTimeMillis()
)

/** Käyttäjän oma ruoka, arvot per 100 g. */
@Entity(tableName = "custom_foods", indices = [Index(value = ["name"], unique = true)])
data class CustomFood(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double
)

@Dao
interface WorkoutDao {
    // ----- Liikkeet -----
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE")
    fun exercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findExercise(name: String): Exercise?

    @Insert
    suspend fun insertExercise(exercise: Exercise): Long

    // ----- Sarjat -----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSet>)

    @Insert
    suspend fun insertSet(set: WorkoutSet): Long

    /** Työsarjojen paras paino ja arvioitu 1RM (Epley) liikkeittäin ennen annettua päivää. */
    @Query(
        """
        SELECT exerciseId, MAX(weight) AS maxWeight,
               MAX(CASE WHEN reps <= 1 THEN weight ELSE weight * (1 + reps / 30.0) END) AS maxE1rm
        FROM sets WHERE epochDay < :day AND warmup = 0 GROUP BY exerciseId
        """
    )
    fun bestsBefore(day: Long): Flow<List<ExerciseBest>>

    @Delete
    suspend fun deleteSet(set: WorkoutSet)

    @Update
    suspend fun updateSet(set: WorkoutSet)

    @Query("UPDATE exercises SET note = :note WHERE id = :exerciseId")
    suspend fun setNote(exerciseId: Long, note: String?)

    @Query("DELETE FROM sets WHERE epochDay = :day AND exerciseId = :exerciseId")
    suspend fun deleteSetsFor(day: Long, exerciseId: Long)

    @Query("SELECT * FROM sets WHERE epochDay = :day ORDER BY createdAt")
    fun setsForDay(day: Long): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM sets WHERE exerciseId = :exerciseId ORDER BY epochDay, createdAt")
    fun setsForExercise(exerciseId: Long): Flow<List<WorkoutSet>>

    @Query("SELECT DISTINCT epochDay FROM sets")
    fun trainingDays(): Flow<List<Long>>

    /** Jokaisen liikkeen edellisen treenikerran työsarjat ennen annettua päivää. */
    @Query(
        """
        SELECT s.* FROM sets s
        WHERE s.warmup = 0
          AND s.epochDay = (SELECT MAX(s2.epochDay) FROM sets s2
                            WHERE s2.exerciseId = s.exerciseId AND s2.epochDay < :day AND s2.warmup = 0)
        ORDER BY s.createdAt
        """
    )
    fun previousSessions(day: Long): Flow<List<WorkoutSet>>

    // ----- Treenikerta (kesto) -----
    @Query("SELECT * FROM workouts WHERE epochDay = :day")
    fun workout(day: Long): Flow<Workout?>

    @Query("SELECT * FROM workouts WHERE epochDay = :day")
    suspend fun workoutOnce(day: Long): Workout?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWorkout(w: Workout)

    @Query("UPDATE workouts SET endedAt = :endedAt WHERE epochDay = :day")
    suspend fun setWorkoutEnded(day: Long, endedAt: Long?)

    // ----- Päivän liikkeet -----
    @Query("SELECT * FROM day_exercises WHERE epochDay = :day ORDER BY position, id")
    fun dayExercises(day: Long): Flow<List<DayExercise>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM day_exercises WHERE epochDay = :day")
    suspend fun maxDayPosition(day: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDayExercises(items: List<DayExercise>)

    @Query("DELETE FROM day_exercises WHERE epochDay = :day AND exerciseId = :exerciseId")
    suspend fun deleteDayExercise(day: Long, exerciseId: Long)

    // ----- Ohjelmat -----
    @Query("SELECT * FROM templates ORDER BY name COLLATE NOCASE")
    fun templates(): Flow<List<Template>>

    @Query("SELECT * FROM template_exercises ORDER BY templateId, position")
    fun templateExercises(): Flow<List<TemplateExercise>>

    @Query("SELECT * FROM template_exercises WHERE templateId = :templateId ORDER BY position")
    suspend fun templateExercisesOf(templateId: Long): List<TemplateExercise>

    @Insert
    suspend fun insertTemplate(template: Template): Long

    @Update
    suspend fun updateTemplate(template: Template)

    @Query("DELETE FROM template_exercises WHERE templateId = :templateId")
    suspend fun clearTemplate(templateId: Long)

    @Insert
    suspend fun insertTemplateExercises(items: List<TemplateExercise>)

    @Query("DELETE FROM templates WHERE id = :templateId")
    suspend fun deleteTemplate(templateId: Long)

    // ----- Ravinto -----
    @Query("SELECT * FROM food_entries WHERE epochDay = :day ORDER BY meal, createdAt")
    fun foodEntries(day: Long): Flow<List<FoodEntry>>

    @Query("SELECT * FROM food_entries WHERE epochDay = :day ORDER BY meal, createdAt")
    suspend fun foodEntriesOnce(day: Long): List<FoodEntry>

    @Query("SELECT DISTINCT epochDay FROM food_entries")
    fun foodDays(): Flow<List<Long>>

    /** Viimeksi kirjatut ruoat (uusin ensin), yksi rivi per nimi. */
    @Query("SELECT * FROM food_entries WHERE id IN (SELECT MAX(id) FROM food_entries GROUP BY name) ORDER BY createdAt DESC LIMIT 30")
    fun recentFoods(): Flow<List<FoodEntry>>

    @Insert
    suspend fun insertFoodEntry(entry: FoodEntry): Long

    @Update
    suspend fun updateFoodEntry(entry: FoodEntry)

    @Delete
    suspend fun deleteFoodEntry(entry: FoodEntry)

    @Query("SELECT * FROM custom_foods ORDER BY name COLLATE NOCASE")
    fun customFoods(): Flow<List<CustomFood>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomFood(food: CustomFood): Long

    @Delete
    suspend fun deleteCustomFood(food: CustomFood)
}

/** Version 2 skeema (jäädytetty, tarkistettu CI:ssä v2-käännöksessä). Käytetään migraatiossa 1 -> 2. */
object Schema2 {
    const val TEMPLATES =
        "CREATE TABLE IF NOT EXISTS `templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
    const val TEMPLATE_EXERCISES =
        "CREATE TABLE IF NOT EXISTS `template_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `templateId` INTEGER NOT NULL, `exerciseId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `targetSets` INTEGER NOT NULL, `targetReps` INTEGER NOT NULL, FOREIGN KEY(`templateId`) REFERENCES `templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    const val IDX_TE_TEMPLATE =
        "CREATE INDEX IF NOT EXISTS `index_template_exercises_templateId` ON `template_exercises` (`templateId`)"
    const val IDX_TE_EXERCISE =
        "CREATE INDEX IF NOT EXISTS `index_template_exercises_exerciseId` ON `template_exercises` (`exerciseId`)"
    const val DAY_EXERCISES =
        "CREATE TABLE IF NOT EXISTS `day_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `epochDay` INTEGER NOT NULL, `exerciseId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `targetSets` INTEGER NOT NULL, `targetReps` INTEGER NOT NULL, FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    const val IDX_DE_DAY_EXERCISE =
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_day_exercises_epochDay_exerciseId` ON `day_exercises` (`epochDay`, `exerciseId`)"
    const val IDX_DE_EXERCISE =
        "CREATE INDEX IF NOT EXISTS `index_day_exercises_exerciseId` ON `day_exercises` (`exerciseId`)"
}

/**
 * Roomin generoimat CREATE-lauseet nykyiselle skeemalle niille tauluille, joita migraatiot muuttavat.
 * CI tarkistaa, että nämä vastaavat Roomia (ja siten että ALTER-lauseet tuottavat oikean skeeman).
 */
object SchemaCheck {
    const val WORKOUTS_V7 =
        "CREATE TABLE IF NOT EXISTS `workouts` (`epochDay` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `endedAt` INTEGER, PRIMARY KEY(`epochDay`))"
    const val SETS_V6 =
        "CREATE TABLE IF NOT EXISTS `sets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `exerciseId` INTEGER NOT NULL, `epochDay` INTEGER NOT NULL, `reps` INTEGER NOT NULL, `weight` REAL NOT NULL, `createdAt` INTEGER NOT NULL, `warmup` INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    const val FOOD_ENTRIES_V5 =
        "CREATE TABLE IF NOT EXISTS `food_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `epochDay` INTEGER NOT NULL, `meal` INTEGER NOT NULL, `name` TEXT NOT NULL, `grams` REAL NOT NULL, `kcal100` REAL NOT NULL, `protein100` REAL NOT NULL, `carbs100` REAL NOT NULL, `fat100` REAL NOT NULL, `fineliId` INTEGER, `createdAt` INTEGER NOT NULL)"
    const val IDX_FOOD_ENTRIES_DAY_V5 =
        "CREATE INDEX IF NOT EXISTS `index_food_entries_epochDay` ON `food_entries` (`epochDay`)"
    const val CUSTOM_FOODS_V5 =
        "CREATE TABLE IF NOT EXISTS `custom_foods` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `kcal100` REAL NOT NULL, `protein100` REAL NOT NULL, `carbs100` REAL NOT NULL, `fat100` REAL NOT NULL)"
    const val IDX_CUSTOM_FOODS_NAME_V5 =
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_foods_name` ON `custom_foods` (`name`)"
    const val EXERCISES_V4 =
        "CREATE TABLE IF NOT EXISTS `exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `note` TEXT)"
    const val TEMPLATE_EXERCISES_V4 =
        "CREATE TABLE IF NOT EXISTS `template_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `templateId` INTEGER NOT NULL, `exerciseId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `targetSets` INTEGER NOT NULL, `targetReps` INTEGER NOT NULL, `targetRepsMax` INTEGER NOT NULL DEFAULT 0, `toFailure` INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(`templateId`) REFERENCES `templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    const val DAY_EXERCISES_V4 =
        "CREATE TABLE IF NOT EXISTS `day_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `epochDay` INTEGER NOT NULL, `exerciseId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `targetSets` INTEGER NOT NULL, `targetReps` INTEGER NOT NULL, `targetRepsMax` INTEGER NOT NULL DEFAULT 0, `toFailure` INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
}

/** v6 -> v7: treenikerran aloitus- ja lopetusaika. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(SchemaCheck.WORKOUTS_V7)
    }
}

/** v5 -> v6: lämmittelysarjat. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `sets` ADD COLUMN `warmup` INTEGER NOT NULL DEFAULT 0")
    }
}

/** v4 -> v5: ravintopäiväkirja (kirjatut ruoat ja omat ruoat). */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(SchemaCheck.FOOD_ENTRIES_V5)
        db.execSQL(SchemaCheck.IDX_FOOD_ENTRIES_DAY_V5)
        db.execSQL(SchemaCheck.CUSTOM_FOODS_V5)
        db.execSQL(SchemaCheck.IDX_CUSTOM_FOODS_NAME_V5)
    }
}

/** v3 -> v4: liikkeen muistiinpano ja failure-tavoite. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `note` TEXT")
        db.execSQL("ALTER TABLE `template_exercises` ADD COLUMN `toFailure` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `day_exercises` ADD COLUMN `toFailure` INTEGER NOT NULL DEFAULT 0")
    }
}

/** v2 -> v3: toistohaarukan yläraja. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `template_exercises` ADD COLUMN `targetRepsMax` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `day_exercises` ADD COLUMN `targetRepsMax` INTEGER NOT NULL DEFAULT 0")
    }
}

/** v1 -> v2: ohjelmat ja päivän liikkeet. Vanhat sarjat säilyvät. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(Schema2.TEMPLATES)
        db.execSQL(Schema2.TEMPLATE_EXERCISES)
        db.execSQL(Schema2.IDX_TE_TEMPLATE)
        db.execSQL(Schema2.IDX_TE_EXERCISE)
        db.execSQL(Schema2.DAY_EXERCISES)
        db.execSQL(Schema2.IDX_DE_DAY_EXERCISE)
        db.execSQL(Schema2.IDX_DE_EXERCISE)
        // Olemassa olevat kirjaukset päivän liikkeiksi
        db.execSQL(
            "INSERT OR IGNORE INTO day_exercises (epochDay, exerciseId, position, targetSets, targetReps) " +
                "SELECT epochDay, exerciseId, 0, 0, 0 FROM sets GROUP BY epochDay, exerciseId ORDER BY MIN(createdAt)"
        )
    }
}

@Database(
    entities = [Exercise::class, WorkoutSet::class, Template::class, TemplateExercise::class, DayExercise::class, FoodEntry::class, CustomFood::class, Workout::class],
    version = AppDatabase.VERSION,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): WorkoutDao

    companion object {
        /** Nykyinen skeemaversio. Nosta tätä ja lisää migraatio, kun tauluja muutetaan. */
        const val VERSION = 7

        @Volatile private var instance: AppDatabase? = null

        /** Sulkee tietokannan (varmuuskopion palautusta varten). */
        fun close() = synchronized(this) {
            instance?.close()
            instance = null
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "treenit.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build().also { instance = it }
            }
    }
}
