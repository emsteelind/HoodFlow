package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_projects")
data class SavedProjectEntity(
    @PrimaryKey
    val id: String,
    val projectName: String,
    val clientName: String,
    val facilitySector: String,
    val countryCode: String,
    val experienceMode: String,
    val ownerEmail: String,
    val kitchenCount: Int,
    val hoodCount: Int,
    val primaryFlowM3h: Double,
    val snapshotJson: String,
    val updatedAtEpochMs: Long
)
