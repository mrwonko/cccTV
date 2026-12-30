package de.stefanmedack.ccctv.persistence.daos

import android.arch.persistence.room.Dao
import android.arch.persistence.room.Insert
import android.arch.persistence.room.OnConflictStrategy
import android.arch.persistence.room.Query
import de.stefanmedack.ccctv.persistence.entities.ConferenceUpdate

@Dao
interface ConferenceUpdateDao {

    @Query("SELECT * FROM conference_updates")
    fun getAll(): List<ConferenceUpdate>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(conferenceUpdate: ConferenceUpdate)

}
