# Keep Room/Compose reflection names if R8 is enabled later.
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>();
}
