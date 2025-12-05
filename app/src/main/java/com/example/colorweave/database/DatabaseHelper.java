package com.example.colorweave.database;

import android.content.Context;
import android.util.Log;
import androidx.room.Room;

public class DatabaseHelper {
    private static final String TAG = "DatabaseHelper";
    private static AppDatabase instance;
    
    public static synchronized AppDatabase getInstance(Context context) {
        if (context == null) {
            Log.e(TAG, "Context is null, cannot create database instance");
            return null;
        }
        
        if (instance == null) {
            try {
                Context appContext = context.getApplicationContext();
                if (appContext == null) {
                    Log.e(TAG, "Application context is null");
                    return null;
                }
                
                instance = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        AppDatabase.DATABASE_NAME
                )
                // Allow main thread queries (Note: Avoid in production)
                .allowMainThreadQueries()
                // 使用默认的journal模式
                .build();
                
                Log.d(TAG, "Database instance created successfully");
            } catch (Exception e) {
                Log.e(TAG, "Failed to create database instance", e);
                return null;
            }
        }
        return instance;
    }
    
    // 关闭数据库的方法
    public static synchronized void closeDatabase() {
        if (instance != null) {
            try {
                instance.close();
                instance = null;
                Log.d(TAG, "Database closed successfully");
            } catch (Exception e) {
                Log.e(TAG, "Failed to close database", e);
            }
        }
    }
}