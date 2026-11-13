package com.mnz.navaride.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folder_rules")
data class FolderRuleEntity(
    @PrimaryKey
    val folderPath: String,
    val isExcluded: Boolean
)

