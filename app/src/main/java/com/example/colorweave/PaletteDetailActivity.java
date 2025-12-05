package com.example.colorweave;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.colorweave.database.AppDatabase;
import com.example.colorweave.database.DatabaseHelper;
import com.example.colorweave.models.ColorPalette;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PaletteDetailActivity extends AppCompatActivity {

    private static final String TAG = "PaletteDetailActivity";
    private TextView tvPaletteName;
    private RecyclerView rvColors;
    private Button btnBack;
    private AppDatabase db;
    private ColorCardAdapter colorAdapter;
    private int currentPaletteId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_palette_detail);

        // 初始化视图组件
        tvPaletteName = findViewById(R.id.tvPaletteName);
        rvColors = findViewById(R.id.rvColors);
        btnBack = findViewById(R.id.btnBack);

        // 初始化数据库
        db = DatabaseHelper.getInstance(this);

        // 初始化RecyclerView和适配器
        rvColors.setLayoutManager(new GridLayoutManager(this, 3)); // 3列网格布局
        colorAdapter = new ColorCardAdapter(new ArrayList<>());
        rvColors.setAdapter(colorAdapter);

        // 设置返回按钮点击事件
        btnBack.setOnClickListener(v -> finish());

        // 获取传递过来的调色板ID
        currentPaletteId = getIntent().getIntExtra("paletteId", -1);
        if (currentPaletteId != -1) {
            loadPaletteDetails(currentPaletteId);
        }
    }

    private void loadPaletteDetails(int paletteId) {
        // 使用异步任务从数据库加载调色板详情
        new Thread(() -> {
            try {
                if (db == null || db.colorPaletteDao() == null) {
                    runOnUiThread(() -> {
                        Toast.makeText(PaletteDetailActivity.this, "Database not initialized", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }

                ColorPalette palette = db.colorPaletteDao().getPaletteById(paletteId);

                // 在UI线程更新视图
                runOnUiThread(() -> {
                    if (palette == null) {
                        Toast.makeText(PaletteDetailActivity.this, "Palette does not exist", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    // 修复乱码问题：确保只显示调色板名称，不添加额外字符
                tvPaletteName.setText(palette.getName());

                    // 解析并显示颜色
                    List<Integer> colors = parseColors(palette.getColors());
                    // 更新RecyclerView中的颜色卡片
                    if (colorAdapter != null) {
                        colorAdapter.updateColors(colors);
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(PaletteDetailActivity.this, "Failed to load palette: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private List<Integer> parseColors(String colorString) {
        List<Integer> colors = new ArrayList<>();
        if (colorString == null || colorString.isEmpty()) {
            return colors;
        }

        try {
            String[] colorValues = colorString.split(",");
            for (String value : colorValues) {
                try {
                    String trimmedValue = value.trim();
                    // 处理十六进制颜色格式（如#FF0000）
                    if (trimmedValue.startsWith("#")) {
                        // 移除#号并转换为整数
                        int color = Color.parseColor(trimmedValue);
                        colors.add(color);
                    } else {
                        // 尝试直接解析为整数（兼容旧格式）
                        colors.add(Integer.parseInt(trimmedValue));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Invalid color format: " + value + ", error: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing colors: " + e.getMessage());
        }
        return colors;
    }

    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Delete")
        .setMessage("Are you sure you want to delete this palette? This action cannot be undone.")
        .setPositiveButton("Delete", (dialog, which) -> deletePalette())
        .setNegativeButton("Cancel", null)
                .show();
    }

    private void deletePalette() {
        if (currentPaletteId == -1 || db == null || db.colorPaletteDao() == null) {
            Toast.makeText(this, "Delete failed: Invalid palette ID or database not initialized", Toast.LENGTH_SHORT).show();
            return;
        }

        // 使用异步任务从数据库删除调色板
        new Thread(() -> {
            try {
                db.colorPaletteDao().deletePaletteById(currentPaletteId);
                runOnUiThread(() -> {
                    Toast.makeText(PaletteDetailActivity.this, "Palette deleted successfully", Toast.LENGTH_SHORT).show();
                    // 删除成功后返回上一页
                    finish();
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(PaletteDetailActivity.this, "Failed to delete palette: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}