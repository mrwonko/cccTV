package de.stefanmedack.ccctv.persistence.entities

import android.arch.persistence.room.ColumnInfo
import android.arch.persistence.room.Entity
import android.arch.persistence.room.PrimaryKey
import org.threeten.bp.LocalDate

/** Remembers when the events of a conference have been fetched, so unchanged conferences do not have to be requested again. */
@Entity(tableName = "conference_updates")
data class ConferenceUpdate(

        @PrimaryKey
        val acronym: String,

        @ColumnInfo(name = "fetched_on")
        val fetchedOn: LocalDate

)
