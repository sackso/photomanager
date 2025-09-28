package com.example.photomanager.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {DescriptionEntity.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {

    // DAO 정의
    public abstract DescriptionDao descriptionDao();

    // 싱글톤 패턴 적용
    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    // 데이터베이스 빌드
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "photo_manager_db")
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}