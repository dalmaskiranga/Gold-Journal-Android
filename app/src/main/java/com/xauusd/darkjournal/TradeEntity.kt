package com.xauusd.darkjournal

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trades")
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val direction: String,
    val setup: String,
    val result: String,
    val entry: String,
    val stopLoss: String,
    val target: String,
    val pnl: Double,
    val notes: String,
    val lotSize: String,
    val exitPrice: String,
    val screenshotPath: String?
) {
    fun toTrade() = Trade(
        date = date,
        direction = direction,
        setup = setup,
        result = result,
        entry = entry,
        stopLoss = stopLoss,
        target = target,
        pnl = pnl,
        notes = notes,
        lotSize = lotSize,
        exitPrice = exitPrice,
        screenshotPath = screenshotPath
    )
}

fun Trade.toEntity(id: Long = 0) = TradeEntity(
    id = id,
    date = date,
    direction = direction,
    setup = setup,
    result = result,
    entry = entry,
    stopLoss = stopLoss,
    target = target,
    pnl = pnl,
    notes = notes,
    lotSize = lotSize,
    exitPrice = exitPrice,
    screenshotPath = screenshotPath
)