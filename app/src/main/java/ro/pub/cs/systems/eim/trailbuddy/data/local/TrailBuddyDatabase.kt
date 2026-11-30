package ro.pub.cs.systems.eim.trailbuddy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [HikeEntity::class, TrackPointEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class TrailBuddyDatabase : RoomDatabase() {
    abstract fun hikeDao(): HikeDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE hikes ADD COLUMN startPlace TEXT")
                db.execSQL("ALTER TABLE hikes ADD COLUMN endPlace TEXT")
            }
        }

        fun create(context: Context): TrailBuddyDatabase =
            Room.databaseBuilder(context, TrailBuddyDatabase::class.java, "trailbuddy.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
