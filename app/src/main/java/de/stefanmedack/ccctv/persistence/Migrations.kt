package de.stefanmedack.ccctv.persistence

import android.arch.persistence.db.SupportSQLiteDatabase
import android.arch.persistence.room.migration.Migration

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("CREATE TABLE IF NOT EXISTS `conference_updates` "
                + "(`acronym` TEXT NOT NULL, `fetched_on` TEXT NOT NULL, PRIMARY KEY(`acronym`))")
    }
}
