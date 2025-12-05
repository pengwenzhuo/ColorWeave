package com.example.colorweave.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.example.colorweave.dao.ColorPaletteDao;
import com.example.colorweave.models.ColorPalette;

@Database(entities = {ColorPalette.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract ColorPaletteDao colorPaletteDao();
    
    // Database name
    public static final String DATABASE_NAME = "color_weave_db";
}