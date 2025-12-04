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
import android.widget.Button;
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
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    // 新增：色彩提取相关变量
    private static final int MAX_COLOR_COUNT = 9; // 最多提取9种颜色
    private ColorCardAdapter colorAdapter;
    private Uri currentPhotoUri; // 保存拍照生成的Uri

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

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
                Toast.makeText(this, "需要权限才能使用功能", Toast.LENGTH_LONG).show();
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
            Toast.makeText(this, "当前设备无可用相机应用", Toast.LENGTH_SHORT).show();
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
                                    List<Integer> colors = new ArrayList<>();
                                    // 遍历所有颜色样本（按出现频率排序）
                                    for (Palette.Swatch swatch : palette.getSwatches()) {
                                        colors.add(swatch.getRgb());
                                        if (colors.size() >= 9) break; // 最多取9种
                                    }
                                    showColorCards(colors); // 展示颜色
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
    }

    // 初始化视图组件（保留原有逻辑）
    private void initViews() {
        imagePreview = findViewById(R.id.imagePreview);
        rvColorCards = findViewById(R.id.rvColorCards);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnPickGallery = findViewById(R.id.btnPickGallery);

        if (btnTakePhoto == null || btnPickGallery == null) {
            Toast.makeText(this, "布局文件缺少按钮ID", Toast.LENGTH_LONG).show();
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
                .setTitle("需要权限")
                .setMessage("为了使用拍照和从相册选择图片功能，需要您授权访问相机和相册。")
                .setPositiveButton("授权", (dialog, which) -> {
                    // 用户点击授权后，调用Dexter正式请求权限（原有逻辑）
                    requestPermissionsWithDexter();
                })
                .setNegativeButton("拒绝", (dialog, which) -> {
                    // 用户拒绝时禁用功能并退出应用
                    Toast.makeText(this, "权限未授予，功能不可用", Toast.LENGTH_SHORT).show();
                    btnTakePhoto.setEnabled(false);
                    btnPickGallery.setEnabled(false);
                    finish(); // 关闭当前Activity，退出应用
                })
                .setCancelable(false)  // 禁止点击对话框外部关闭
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
                            Toast.makeText(MainActivity.this, "权限未授予，功能不可用", Toast.LENGTH_SHORT).show();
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
        // 绑定点击事件
        btnTakePhoto.setOnClickListener(v -> takePhoto());
        btnPickGallery.setOnClickListener(v -> pickFromGallery());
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
                            Toast.makeText(this, "未选择有效图片", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }


}


