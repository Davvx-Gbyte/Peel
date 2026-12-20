package com.aistudio.peelwall.rkvtzp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StickerDao {
    @Query("SELECT * FROM stickers ORDER BY zIndex ASC, stackOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<StickerRecord>>

    @Query("SELECT COUNT(*) FROM stickers")
    suspend fun count(): Int

    @Query("SELECT MAX(zIndex) FROM stickers")
    suspend fun maxZIndex(): Int?

    @Query("SELECT * FROM stickers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StickerRecord?

    @Query("SELECT * FROM stickers WHERE stackId = :stackId ORDER BY stackOrder ASC")
    suspend fun getStackCards(stackId: String): List<StickerRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sticker: StickerRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stickers: List<StickerRecord>)

    @Update
    suspend fun update(sticker: StickerRecord)

    @Update
    suspend fun updateAll(stickers: List<StickerRecord>)

    @Query("DELETE FROM stickers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE stickers SET noteText = :newText WHERE noteText IN ('Grab the curled corner to peel', 'Grab the curled corner to peel!')")
    suspend fun replaceLegacyDefaultNote(newText: String)
}
