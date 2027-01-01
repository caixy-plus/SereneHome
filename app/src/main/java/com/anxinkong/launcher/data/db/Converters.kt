package com.anxinkong.launcher.data.db

import androidx.room.TypeConverter
import com.anxinkong.launcher.data.model.HomeItemType
import com.anxinkong.launcher.data.model.ScheduleMode
import com.anxinkong.launcher.data.model.TimeWindow
import com.anxinkong.launcher.data.model.WallpaperEngineType
import com.anxinkong.launcher.data.model.WallpaperStyle
import org.json.JSONArray
import org.json.JSONObject

class Converters {
    @TypeConverter
    fun fromHomeItemType(value: HomeItemType): String = value.name

    @TypeConverter
    fun toHomeItemType(value: String): HomeItemType =
        runCatching { HomeItemType.valueOf(value) }.getOrDefault(HomeItemType.APP)

    @TypeConverter
    fun fromScheduleMode(value: ScheduleMode): String = value.name

    @TypeConverter
    fun toScheduleMode(value: String): ScheduleMode =
        runCatching { ScheduleMode.valueOf(value) }.getOrDefault(ScheduleMode.ALLOW_ONLY_IN_WINDOWS)

    @TypeConverter
    fun fromWallpaperStyle(value: WallpaperStyle): String = value.name

    @TypeConverter
    fun toWallpaperStyle(value: String): WallpaperStyle =
        runCatching { WallpaperStyle.valueOf(value) }.getOrDefault(WallpaperStyle.FLUID_MESH)

    @TypeConverter
    fun fromWallpaperEngineType(value: WallpaperEngineType): String = value.name

    @TypeConverter
    fun toWallpaperEngineType(value: String): WallpaperEngineType =
        runCatching { WallpaperEngineType.valueOf(value) }.getOrDefault(WallpaperEngineType.LOCAL_PROCEDURAL)

    @TypeConverter
    fun fromStringList(value: List<String>): String {
        val arr = JSONArray()
        value.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        if (value.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(value)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromTimeWindowList(value: List<TimeWindow>): String {
        val arr = JSONArray()
        value.forEach { window ->
            val obj = JSONObject()
            obj.put("start", window.startMinuteOfDay)
            obj.put("end", window.endMinuteOfDay)
            val days = JSONArray()
            window.daysOfWeek.sorted().forEach { days.put(it) }
            obj.put("days", days)
            arr.put(obj)
        }
        return arr.toString()
    }

    @TypeConverter
    fun toTimeWindowList(value: String): List<TimeWindow> {
        if (value.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(value)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val daysArr = obj.optJSONArray("days")
                    val days = mutableSetOf<Int>()
                    if (daysArr != null) {
                        for (j in 0 until daysArr.length()) {
                            days.add(daysArr.getInt(j))
                        }
                    } else {
                        days.addAll(TimeWindow.ALL_DAYS)
                    }
                    add(
                        TimeWindow(
                            startMinuteOfDay = obj.getInt("start"),
                            endMinuteOfDay = obj.getInt("end"),
                            daysOfWeek = days
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
