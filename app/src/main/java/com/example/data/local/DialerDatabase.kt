package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.CallRecordDao
import com.example.data.local.dao.ContactDao
import com.example.data.local.entity.CallRecordEntity
import com.example.data.local.entity.ContactEntity

@Database(
  entities = [ContactEntity::class, CallRecordEntity::class],
  version = 4,
  exportSchema = false,
)
abstract class DialerDatabase : RoomDatabase() {
  abstract fun contactDao(): ContactDao

  abstract fun callRecordDao(): CallRecordDao

  companion object {
    @Volatile private var INSTANCE: DialerDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE call_records ADD COLUMN durationSeconds INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL("ALTER TABLE call_records ADD COLUMN systemCallId INTEGER")
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE contacts ADD COLUMN speedDialOrder INTEGER NOT NULL DEFAULT 0"
          )
        }
      }

    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE call_records ADD COLUMN isWifiCall INTEGER NOT NULL DEFAULT 0"
          )
        }
      }

    fun getInstance(context: Context): DialerDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                DialerDatabase::class.java,
                "dialer_contacts.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
