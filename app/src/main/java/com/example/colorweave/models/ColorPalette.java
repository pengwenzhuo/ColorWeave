package com.example.colorweave.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "color_palettes")
public class ColorPalette {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    @ColumnInfo(name = "name")
    private String name;
    
    @ColumnInfo(name = "colors")
    private String colors; // 存储为逗号分隔的颜色值字符串，如"#FF0000,#00FF00,#0000FF"
    
    @ColumnInfo(name = "created_at")
    private Long createdAt; // 使用Long类型存储时间戳
    
    // 构造函数
    public ColorPalette(String name, String colors) {
        this.name = name;
        this.colors = colors;
        this.createdAt = System.currentTimeMillis(); // 使用当前时间戳
    }
    
    // Getters and Setters
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getColors() {
        return colors;
    }
    
    public void setColors(String colors) {
        this.colors = colors;
    }
    
    public Long getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }
}