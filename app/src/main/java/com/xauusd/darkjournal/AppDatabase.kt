package com.xauusd.darkjournal

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [TradeEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tradeDao(): TradeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dmarket.db"
                ).build().also { INSTANCE = it }
            }
    }
}
suspend fun migrateFromSharedPreferences(context: Context, dao: TradeDao) {
    val prefs = context.getSharedPreferences("gold_journal", Context.MODE_PRIVATE)
    val saved = prefs.getString("trades", null) ?: return

    try {
        val array = org.json.JSONArray(saved)
        if (array.length() == 0) return

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            dao.insert(
                TradeEntity(
                    date = obj.optString("date"),
                    direction = obj.optString("direction"),
                    setup = obj.optString("setup"),
                    result = obj.optString("result"),
                    entry = obj.optString("entry"),
                    stopLoss = obj.optString("stopLoss"),
                    target = obj.optString("target"),
                    pnl = obj.optDouble("pnl", 0.0),
                    notes = obj.optString("notes"),
                    lotSize = obj.optString("lotSize", "0.01"),
                    exitPrice = obj.optString("exitPrice", ""),
                    screenshotPath = obj.optString("screenshotPath", "").takeIf { it.isNotBlank() }
                )
            )
        }

        // Clear old storage so migration doesn't re-run
        prefs.edit().remove("trades").apply()
    } catch (e: Exception) {
        android.util.Log.e("DMarket", "Migration failed", e)
    }
}