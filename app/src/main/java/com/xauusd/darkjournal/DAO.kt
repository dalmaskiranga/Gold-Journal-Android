package com.xauusd.darkjournal

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeDao {
    @Query("SELECT * FROM trades ORDER BY date DESC")
    fun observeAll(): Flow<List<TradeEntity>>

    @Query("SELECT * FROM trades ORDER BY date DESC")
    suspend fun getAll(): List<TradeEntity>

    @Insert
    suspend fun insert(trade: TradeEntity): Long

    @Update
    suspend fun update(trade: TradeEntity)

    @Delete
    suspend fun delete(trade: TradeEntity)

    @Query("DELETE FROM trades")
    suspend fun deleteAll()


}