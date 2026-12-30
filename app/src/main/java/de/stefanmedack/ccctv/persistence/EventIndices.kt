package de.stefanmedack.ccctv.persistence

import android.arch.persistence.db.SupportSQLiteDatabase
import android.arch.persistence.room.RoomDatabase

/**
 * Creates indices for the home screen, which would otherwise read all events several times.
 *
 * They are not declared in the entity, because that needs a new database version, which older versions of the app can not open.
 * If the version has to be increased anyway: Room does not accept undeclared indices after a migration,
 * so the migration has to drop them first or they have to be declared from then on.
 */
object EventIndices : RoomDatabase.Callback() {

    override fun onOpen(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `event_popularity_idx` ON `events` (`view_count`, `date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `event_date_idx` ON `events` (`date`)")
    }

}
