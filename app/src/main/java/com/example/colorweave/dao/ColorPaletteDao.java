package com.example.colorweave.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.colorweave.models.ColorPalette;

import java.util.List;

@Dao
public interface ColorPaletteDao {
    @Query("SELECT * FROM color_palettes ORDER BY created_at DESC")
    List<ColorPalette> getAllPalettes();
    
    @Query("SELECT * FROM color_palettes WHERE id = :id")
    ColorPalette getPaletteById(int id);
    
    @Insert
    void insertPalette(ColorPalette palette);
    
    @Update
    void updatePalette(ColorPalette palette);
    
    @Delete
    void deletePalette(ColorPalette palette);
    
    @Query("DELETE FROM color_palettes WHERE id = :id")
    void deletePaletteById(int id);
}