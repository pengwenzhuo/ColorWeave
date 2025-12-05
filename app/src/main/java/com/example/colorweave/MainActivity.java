package com.example.colorweave;

// 新增导入（用于权限检查和对话框）

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.colorweave.database.AppDatabase;
import com.example.colorweave.database.DatabaseHelper;
import com.example.colorweave.models.ColorPalette;
import com.karumi.dexter.Dexter;
import com.karumi.dexter.MultiplePermissionsReport;
import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionRequest;
import com.karumi.dexter.listener.multi.MultiplePermissionsListener;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    // 视图组件
    private ImageView imagePreview;
    private RecyclerView rvColorCards;
    private Button btnTakePhoto;
    private Button btnPickGallery;
    private Button btnBack; // 返回按钮
    private Button btnSavePalette; // 保存调色板按钮
    private Button btnViewHistory; // 查看历史记录按钮
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    // 新增：色彩提取相关变量
    private static final int MAX_COLOR_COUNT = 9; // 最多提取9种颜色
    private ColorCardAdapter colorAdapter;
    private Uri currentPhotoUri; // 保存拍照生成的Uri
    private List<Integer> currentColors; // 当前提取的颜色列表
    private AppDatabase db; // 数据库实例

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化数据库
        db = DatabaseHelper.getInstance(this);
        
        initViews();
        initActivityResultLauncher();
        initColorRecyclerView();
    }

    // 新增：在onStart中触发权限检查（保留）
    @Override
    protected void onStart() {
        super.onStart();
        Permission.checkPermission(this); // 触发权限请求（若未授权）
    }

    // 新增：在onResume中确认权限状态（保留）
    @Override
    protected void onResume() {
        super.onResume();
        if (Permission.isPermissionGranted(this)) {
            Log.i("PERMISSION", "请求权限成功");
            bindButtonListeners(); // 权限已授予，绑定按钮事件
        }
    }

    // 新增：处理权限请求结果（保留）
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == Permission.REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                // 拒绝权限时提示用户，而非直接退出
                Toast.makeText(this, "Permissions are required to use the features", Toast.LENGTH_LONG).show();
                // 可选：跳转到设置页引导用户开启权限
                // startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            } else {
                bindButtonListeners(); // 确保此方法内无空指针
            }
        }
    }

    // 初始化RecyclerView（新增）
    private void initColorRecyclerView() {
        rvColorCards.setLayoutManager(new GridLayoutManager(this, 3)); // 3列网格
        colorAdapter = new ColorCardAdapter(new ArrayList<>());
        rvColorCards.setAdapter(colorAdapter);
    }

    // 补充：拍照功能具体实现（原takePhoto方法）
    private void takePhoto() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            // 创建临时文件保存拍照结果
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            if (photoFile != null) {
                // 使用FileProvider生成Uri（需在AndroidManifest.xml中配置）
                // 修正 authorities 与 AndroidManifest 一致
                currentPhotoUri = FileProvider.getUriForFile(this,
                        "com.example.colorweave.fileprovider", // 此处修正包名
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, currentPhotoUri);
                imagePickerLauncher.launch(takePictureIntent);
            }
        } else {
            Toast.makeText(this, "No camera app available", Toast.LENGTH_SHORT).show();
        }
    }

    // 创建临时图片文件
    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(
                imageFileName,  /* 前缀 */
                ".jpg",         /* 后缀 */
                storageDir      /* 目录 */
        );
    }

    // 补充：相册选择功能具体实现（原pickFromGallery方法）
    private void pickFromGallery() {
        Intent pickIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickIntent.setType("image/*"); // 仅选择图片
        imagePickerLauncher.launch(pickIntent);
    }

    // 扩展：提取图片中的9种主要颜色（原extractColorsFromImage方法）
    private void extractColorsFromImage(Uri imageUri) {
        // 使用Glide加载图片为Bitmap（避免OOM）
        Glide.with(this)
                .asBitmap()
                .load(imageUri)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap bitmap, Transition<? super Bitmap> transition) {
                        // 通过Palette提取最多9种主要颜色
                        Palette.from(bitmap)
                                .maximumColorCount(9) // 关键：限制提取9种颜色
                                .generate(palette -> {
                                    currentColors = new ArrayList<>();
                                    // 遍历所有颜色样本（按出现频率排序）
                                    for (Palette.Swatch swatch : palette.getSwatches()) {
                                        currentColors.add(swatch.getRgb());
                                        if (currentColors.size() >= 9) break; // 最多取9种
                                    }
                                    showColorCards(currentColors); // 展示颜色
                                });
                    }

                    @Override
                    public void onLoadCleared(Drawable placeholder) {
                        // 清理资源（可选）
                    }
                });
    }

    // 扩展：显示颜色卡片（原showColorCards方法）
    private void showColorCards(List<Integer> colors) {
        // 初始化RecyclerView（仅首次调用时设置）
        if (rvColorCards.getAdapter() == null) {
            rvColorCards.setLayoutManager(new GridLayoutManager(this, 3)); // 3列网格
            rvColorCards.setAdapter(new ColorCardAdapter(colors));
        } else {
            // 更新已有适配器的数据
            ((ColorCardAdapter) rvColorCards.getAdapter()).updateColors(colors);
        }
        
        // 显示返回按钮，隐藏拍照和上传按钮，显示保存按钮
        btnBack.setVisibility(android.view.View.VISIBLE);
        btnTakePhoto.setVisibility(android.view.View.GONE);
        btnPickGallery.setVisibility(android.view.View.GONE);
        btnSavePalette.setVisibility(android.view.View.VISIBLE);
    }

    // 初始化视图组件（保留原有逻辑）
    private void initViews() {
        imagePreview = findViewById(R.id.imagePreview);
        rvColorCards = findViewById(R.id.rvColorCards);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnPickGallery = findViewById(R.id.btnPickGallery);
        btnBack = findViewById(R.id.btnBack); // 初始化返回按钮
        btnSavePalette = findViewById(R.id.btnSavePalette); // 初始化保存按钮
        btnViewHistory = findViewById(R.id.btnViewHistory); // 初始化历史记录按钮

        if (btnTakePhoto == null || btnPickGallery == null || btnBack == null || 
            btnSavePalette == null || btnViewHistory == null) {
            Toast.makeText(this, "Layout file missing button ID", Toast.LENGTH_LONG).show();
            return;
        }
    }

    // 合并后的权限请求方法（修改为直接请求权限）
    private void requestPermissions() {
        // 检查当前是否已授予所需权限
        boolean isCameraGranted = ContextCompat.checkSelfPermission(this,
                android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean isStorageGranted = ContextCompat.checkSelfPermission(this,
                android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

        if (isCameraGranted && isStorageGranted) {
            bindButtonListeners();
        } else {
            // 直接请求权限（移除原对话框逻辑）
            requestPermissionsWithDexter();
        }
    }


    // 自定义权限说明对话框（修改拒绝按钮逻辑）
    private void showPermissionRationaleDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Permission Required")
        .setMessage("To use the camera and photo selection features, you need to grant access to the camera and photo album.")
        .setPositiveButton("Grant", (dialog, which) -> {
        // User clicks grant, call Dexter to request permissions (existing logic)
        requestPermissionsWithDexter();
        })
        .setNegativeButton("Deny", (dialog, which) -> {
        // User denies, disable features and exit app
        Toast.makeText(this, "Permissions not granted, features unavailable", Toast.LENGTH_SHORT).show();
        btnTakePhoto.setEnabled(false);
        btnPickGallery.setEnabled(false);
        finish(); // Close current Activity, exit app
        })
        .setCancelable(false)  // Disable closing dialog by clicking outside
        .show();
    }

    // 使用Dexter正式请求权限（原requestPermissions方法逻辑迁移至此）
    private void requestPermissionsWithDexter() {
        Dexter.withContext(this)
                .withPermissions(
                        android.Manifest.permission.CAMERA,
                        android.Manifest.permission.READ_EXTERNAL_STORAGE
                )
                .withListener(new MultiplePermissionsListener() {
                    @Override
                    public void onPermissionsChecked(MultiplePermissionsReport report) {
                        if (!report.areAllPermissionsGranted()) {
                            Toast.makeText(MainActivity.this, "Permissions not granted, features unavailable", Toast.LENGTH_SHORT).show();
                            // 关键修复：明确禁用按钮（避免误启用）
                            btnTakePhoto.setEnabled(false);
                            btnPickGallery.setEnabled(false);
                        } else {
                            // 关键修复：授权后立即启用并绑定事件
                            bindButtonListeners();
                        }
                    }

                    @Override
                    public void onPermissionRationaleShouldBeShown(List<PermissionRequest> permissions, PermissionToken token) {
                        token.continuePermissionRequest();
                    }
                }).check();
    }

    // 绑定按钮点击事件（提取公共方法）
    private void bindButtonListeners() {
        // 关键修复：授权后重新启用按钮
        btnTakePhoto.setEnabled(true);
        btnPickGallery.setEnabled(true);
        btnViewHistory.setEnabled(true);
        // 绑定点击事件
        btnTakePhoto.setOnClickListener(v -> takePhoto());
        btnPickGallery.setOnClickListener(v -> pickFromGallery());
        // 绑定返回按钮点击事件
        btnBack.setOnClickListener(v -> resetToMainView());
        // 绑定保存按钮点击事件
        btnSavePalette.setOnClickListener(v -> showSavePaletteDialog());
        // 绑定查看历史记录按钮点击事件
        btnViewHistory.setOnClickListener(v -> showPaletteHistory());
    }

    // 新增：图片预览方法（解决标红问题）
    private void showImagePreview(Uri imageUri) {
        // 使用Glide加载图片到imagePreview（避免OOM）
        Glide.with(this)
                .load(imageUri)
                .into(imagePreview);
    }

    // 合并后的Activity Result初始化方法（保留完整逻辑）
    private void initActivityResultLauncher() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        Intent data = result.getData();
                        Uri imageUri;
                        // 区分拍照（使用FileProvider）和相册选择（data.getData()）
                        if (data == null || data.getData() == null) {
                            // 拍照场景：使用预先保存的currentPhotoUri
                            imageUri = currentPhotoUri;
                        } else {
                            // 相册选择场景：直接获取data中的Uri
                            imageUri = data.getData();
                        }
                        if (imageUri != null) {
                            showImagePreview(imageUri);
                            extractColorsFromImage(imageUri);
                        } else {
                            Toast.makeText(this, "No valid image selected", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }
    
    // 新增：重置到主视图（返回主页面）
    private void resetToMainView() {
        // 清空图片预览
        if (imagePreview != null) {
            imagePreview.setImageDrawable(null);
        }
        // 清空颜色列表和适配器
        if (currentColors != null) {
            currentColors.clear();
        }
        if (rvColorCards != null && rvColorCards.getAdapter() != null) {
            ((ColorCardAdapter) rvColorCards.getAdapter()).updateColors(new ArrayList<>());
        }
        // 隐藏返回按钮和保存按钮
        if (btnBack != null) {
            btnBack.setVisibility(android.view.View.GONE);
        }
        if (btnSavePalette != null) {
            btnSavePalette.setVisibility(android.view.View.GONE);
        }
        // 显示拍照和上传按钮
        if (btnTakePhoto != null) {
            btnTakePhoto.setVisibility(android.view.View.VISIBLE);
        }
        if (btnPickGallery != null) {
            btnPickGallery.setVisibility(android.view.View.VISIBLE);
        }
        if (btnViewHistory != null) {
            btnViewHistory.setVisibility(android.view.View.VISIBLE);
        }
    }
    
    // 新增：显示保存调色板对话框
    private void showSavePaletteDialog() {
        if (currentColors == null || currentColors.isEmpty()) {
            Toast.makeText(this, "No colors to save", Toast.LENGTH_SHORT).show();
            return;
        }
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_save_palette, null);
        EditText etPaletteName = dialogView.findViewById(R.id.etPaletteName);
        
        builder.setTitle("Save Palette")
               .setView(dialogView)
               .setPositiveButton("Save", (dialog, which) -> {
                   String paletteName = etPaletteName.getText().toString().trim();
                   if (paletteName.isEmpty()) {
                       paletteName = "Unnamed" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
                   }
                   
                   // Save palette (using async task)
                   savePalette(paletteName, currentColors);
               })
               .setNegativeButton("Cancel", null)
               .show();
    }
    
    // 新增：异步保存调色板到数据库
    private void savePalette(String name, List<Integer> colors) {
        if (name == null || colors == null || colors.isEmpty()) {
            Toast.makeText(this, "Invalid parameters, cannot save", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 将颜色列表转换为逗号分隔的字符串
        StringBuilder colorsStr = new StringBuilder();
        for (int i = 0; i < colors.size(); i++) {
            colorsStr.append(String.format("#%06X", (0xFFFFFF & colors.get(i))));
            if (i < colors.size() - 1) {
                colorsStr.append(",");
            }
        }
        
        ColorPalette palette = new ColorPalette(name, colorsStr.toString());
        
        // 使用异步任务保存到数据库
        new Thread(() -> {
            try {
                if (db != null && db.colorPaletteDao() != null) {
                    db.colorPaletteDao().insertPalette(palette);
                    // 在UI线程显示成功消息
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "Palette saved successfully!", Toast.LENGTH_SHORT).show();
                    });
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "Database not initialized", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                // 在UI线程显示错误消息
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Save failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
    
    // 新增：显示调色板历史记录
    private void showPaletteHistory() {
        try {
            if (db == null || db.colorPaletteDao() == null) {
                Toast.makeText(MainActivity.this, "Database not initialized", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 跳转到HistoryActivity
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(MainActivity.this, "Cannot open history page", Toast.LENGTH_SHORT).show();
        }
    }
    
    // 新增：显示选中的历史调色板
    private void showSelectedPalette(ColorPalette palette) {
        if (palette == null) {
            Toast.makeText(this, "Palette does not exist", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 清空当前图片预览
        if (imagePreview != null) {
            imagePreview.setImageDrawable(null);
        }
        
        // 解析颜色字符串
        List<Integer> colors = new ArrayList<>();
        String colorsString = palette.getColors();
        if (colorsString != null && !colorsString.isEmpty()) {
            String[] colorValues = colorsString.split(",");
            for (String colorStr : colorValues) {
                if (colorStr != null && colorStr.startsWith("#") && colorStr.length() >= 7) {
                    try {
                        colors.add(Integer.parseInt(colorStr.substring(1), 16));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        }
        
        // 更新当前颜色列表并显示
        currentColors = colors;
        showColorCards(colors);
        
        // 可以选择性地显示调色板名称
        String paletteName = palette.getName();
        if (paletteName != null && !paletteName.isEmpty()) {
            Toast.makeText(this, "Loaded: " + paletteName, Toast.LENGTH_SHORT).show();
        }
    }
}