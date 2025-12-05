package com.example.colorweave;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.EditText;
import android.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.colorweave.database.AppDatabase;
import com.example.colorweave.database.DatabaseHelper;
import com.example.colorweave.models.ColorPalette;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private static final String TAG = "HistoryActivity";
    private RecyclerView rvPaletteHistory;
    private PaletteHistoryAdapter adapter;
    private AppDatabase db;
    private List<ColorPalette> paletteList;
    private Button btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // 初始化数据库
        db = DatabaseHelper.getInstance(this);
        rvPaletteHistory = findViewById(R.id.rvPaletteHistory);
        btnBack = findViewById(R.id.btnBack);

        // 设置返回按钮点击事件
        btnBack.setOnClickListener(v -> finish());
        
        // 设置RecyclerView
        rvPaletteHistory.setLayoutManager(new LinearLayoutManager(this));
        paletteList = new ArrayList<>();
        adapter = new PaletteHistoryAdapter(paletteList);
        rvPaletteHistory.setAdapter(adapter);

        // 加载历史记录
        loadHistoryPalettes();
    }

    private void loadHistoryPalettes() {
        // 使用异步任务从数据库加载历史记录
        new Thread(() -> {
            try {
                if (db == null || db.colorPaletteDao() == null) {
                    runOnUiThread(() -> {
                        Toast.makeText(HistoryActivity.this, "Database not initialized", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }

                List<ColorPalette> palettes = db.colorPaletteDao().getAllPalettes();

                // 在UI线程更新列表
                runOnUiThread(() -> {
                    if (palettes == null || palettes.isEmpty()) {
                        Toast.makeText(HistoryActivity.this, "No saved palettes yet", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    paletteList.clear();
                    paletteList.addAll(palettes);
                    adapter.notifyDataSetChanged();
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(HistoryActivity.this, "Failed to load history: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    // 调色板历史记录适配器
    private class PaletteHistoryAdapter extends RecyclerView.Adapter<PaletteHistoryAdapter.PaletteViewHolder> {

        private List<ColorPalette> palettes;

        public PaletteHistoryAdapter(List<ColorPalette> palettes) {
            this.palettes = palettes != null ? palettes : new ArrayList<>();
        }

        @NonNull
        @Override
        public PaletteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_palette_history, parent, false);
            return new PaletteViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PaletteViewHolder holder, int position) {
            if (palettes == null || palettes.isEmpty() || position >= palettes.size()) {
                return;
            }

            ColorPalette palette = palettes.get(position);
            holder.tvPaletteName.setText(palette.getName());

            // 显示部分色彩
            displayPartialColors(palette.getColors(), holder);

            // 设置点击事件
            holder.itemView.setOnClickListener(v -> {
                // 启动展示详细调色板的Activity
                Intent intent = new Intent(HistoryActivity.this, PaletteDetailActivity.class);
                intent.putExtra("paletteId", palette.getId());
                startActivity(intent);
            });

            // 重命名按钮点击事件
            holder.btnRename.setOnClickListener(v -> {
                // 阻止事件冒泡 - 使用现代API
                v.setClickable(true);
                showRenameDialog(palette);
            });

            // 删除按钮点击事件
            holder.btnDelete.setOnClickListener(v -> {
                // 阻止事件冒泡 - 使用现代API
                v.setClickable(true);
                showDeleteConfirmationDialog(palette);
            });
        }

        @Override
        public int getItemCount() {
            return palettes != null ? palettes.size() : 0;
        }

        private void displayPartialColors(String colorString, PaletteViewHolder holder) {
            if (colorString == null || colorString.isEmpty()) {
                return;
            }

            try {
                // 解析颜色字符串
                String[] colorValues = colorString.split(",");
                List<ImageView> colorViews = Arrays.asList(
                        holder.ivColor1, holder.ivColor2, holder.ivColor3, holder.ivColor4, holder.ivColor5
                );

                // 重置所有颜色视图状态
                for (int i = 0; i < colorViews.size(); i++) {
                    ImageView colorView = colorViews.get(i);
                    if (colorView != null) {
                        if (i < colorValues.length) {
                            try {
                                String trimmedValue = colorValues[i].trim();
                                int color;
                                // 处理十六进制颜色格式（如#FF0000）
                                if (trimmedValue.startsWith("#")) {
                                    color = android.graphics.Color.parseColor(trimmedValue);
                                } else {
                                    // 尝试直接解析为整数（兼容旧格式）
                                    color = Integer.parseInt(trimmedValue);
                                }
                                // 设置颜色并显示
                                colorView.setVisibility(View.VISIBLE);
                                colorView.setPadding(4, 4, 4, 4);
                                colorView.setBackgroundColor(color);
                                 
                            } catch (Exception e) {
                                Log.e(TAG, "Invalid color format: " + colorValues[i] + ", error: " + e.getMessage());
                                colorView.setVisibility(View.GONE);
                            }
                        } else {
                            // 超过可用颜色数量的视图隐藏
                            colorView.setVisibility(View.GONE);
                        }
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error displaying colors: " + e.getMessage());
            }
        }

        class PaletteViewHolder extends RecyclerView.ViewHolder {
            TextView tvPaletteName;
            ImageView ivColor1, ivColor2, ivColor3, ivColor4, ivColor5;
            Button btnRename, btnDelete;

            public PaletteViewHolder(@NonNull View itemView) {
                super(itemView);
                tvPaletteName = itemView.findViewById(R.id.tvPaletteName);
                ivColor1 = itemView.findViewById(R.id.ivColor1);
                ivColor2 = itemView.findViewById(R.id.ivColor2);
                ivColor3 = itemView.findViewById(R.id.ivColor3);
                ivColor4 = itemView.findViewById(R.id.ivColor4);
                ivColor5 = itemView.findViewById(R.id.ivColor5);
                btnRename = itemView.findViewById(R.id.btnRename);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }

    // 显示重命名对话框
    private void showRenameDialog(ColorPalette palette) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Rename Palette");

        final EditText input = new EditText(this);
        input.setText(palette.getName());
        input.setSelection(input.getText().length());
        builder.setView(input);

        builder.setPositiveButton("OK", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                renamePalette(palette.getId(), newName);
            } else {
                Toast.makeText(HistoryActivity.this, "Name cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.create().show();
    }

    // 重命名调色板
    private void renamePalette(int paletteId, String newName) {
        new Thread(() -> {
            try {
                if (db != null && db.colorPaletteDao() != null) {
                    ColorPalette palette = db.colorPaletteDao().getPaletteById(paletteId);
                    if (palette != null) {
                        palette.setName(newName);
                        db.colorPaletteDao().updatePalette(palette);
                        runOnUiThread(() -> {
                            loadHistoryPalettes();
                            Toast.makeText(HistoryActivity.this, "Rename successful", Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(HistoryActivity.this, "Failed to rename: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    // 显示删除确认对话框
    private void showDeleteConfirmationDialog(ColorPalette palette) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Confirm Delete")
                .setMessage("Are you sure you want to delete palette '" + palette.getName() + "'?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deletePalette(palette.getId());
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                });
        builder.create().show();
    }

    // 删除调色板
    private void deletePalette(int paletteId) {
        new Thread(() -> {
            try {
                if (db != null && db.colorPaletteDao() != null) {
                    db.colorPaletteDao().deletePaletteById(paletteId);
                    runOnUiThread(() -> {
                        loadHistoryPalettes();
                        Toast.makeText(HistoryActivity.this, "Deletion successful", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(HistoryActivity.this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}