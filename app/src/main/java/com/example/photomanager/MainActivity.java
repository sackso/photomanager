package com.example.photomanager;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.example.photomanager.adapter.GalleryAdapter;
import com.example.photomanager.model.PhotoItem;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// 갤러리 아이템 클릭 리스너 인터페이스를 구현합니다. (C 화면 이동 준비)
public class MainActivity extends AppCompatActivity implements GalleryAdapter.OnItemClickListener {

    private static final String TAG = "MainActivity";
    private static final int REQUEST_CODE_PERMISSIONS = 100;

    private RecyclerView recyclerView;
    private GalleryAdapter adapter;
    private List<PhotoItem> photoList;

    // 비동기 처리를 위한 ExecutorService와 UI 스레드 핸들러
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView_gallery);

        // 권한 확인 및 요청 로직 호출 (6.4.1)
        checkAndRequestPermissions();
    }

    /**
     * 6.4.1 권한 확인 및 요청
     */
    private void checkAndRequestPermissions() {
        // Android 13 (API 33) 이상에서는 READ_MEDIA_IMAGES 권한 사용, 그 이하는 READ_EXTERNAL_STORAGE 사용
        String permission = android.os.Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            // 권한이 없으면 요청
            ActivityCompat.requestPermissions(this, new String[]{permission}, REQUEST_CODE_PERMISSIONS);
        } else {
            // 권한이 이미 있으면 사진 로딩 시작
            loadPhotos();
        }
    }

    // 권한 요청 결과 처리
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadPhotos(); // 권한 승인 시 사진 로딩 시작
            } else {
                Toast.makeText(this, "사진 접근 권한이 거부되었습니다. 갤러리 기능을 사용할 수 없습니다.", Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * 6.4.2 데이터 비동기 로딩 및 6.4.3 RecyclerView 초기화
     */
    private void loadPhotos() {
        // RecyclerView 초기화 (6.4.3)
        photoList = new ArrayList<>();
        adapter = new GalleryAdapter(this, photoList, this);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3)); // 3열 그리드 설정
        recyclerView.setAdapter(adapter);

        // 백그라운드 스레드에서 데이터 로딩 실행
        executorService.execute(() -> {
            List<PhotoItem> loadedPhotos = new ArrayList<>();

            // MediaStore 쿼리
            Uri collectionUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            String[] projection = new String[]{
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.DATA, // 실제 파일 경로 (ExifInterface 사용을 위해 필요)
            };

            // 최신 사진 순으로 정렬
            String sortOrder = MediaStore.Images.Media.DATE_ADDED + " DESC";

            try (Cursor cursor = getContentResolver().query(collectionUri, projection, null, null, sortOrder)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                    int dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);

                    do {
                        long id = cursor.getLong(idColumn);
                        String dataPath = cursor.getString(dataColumn);
                        Uri contentUri = ContentUris.withAppendedId(collectionUri, id);

                        double latitude = 0.0;
                        double longitude = 0.0;

                        // GPS 정보 추출 (2.0 지도 기능의 필수 요소)
                        try {
                            // ExifInterface를 사용하여 파일 경로에서 GPS 메타데이터 읽기
                            ExifInterface exifInterface = new ExifInterface(dataPath);
                            float[] latLong = new float[2];
                            boolean hasLatLong = exifInterface.getLatLong(latLong);

                            if (hasLatLong) {
                                latitude = (double) latLong[0];
                                longitude = (double) latLong[1];
                            }
                        } catch (IOException e) {
                            Log.e(TAG, "ExifInterface error: " + e.getMessage());
                        }

                        // PhotoItem 생성 및 리스트에 추가
                        loadedPhotos.add(new PhotoItem(id, dataPath, contentUri, latitude, longitude));

                    } while (cursor.moveToNext());
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading photos: " + e.getMessage());
            }

            // UI 스레드로 결과 전달
            mainHandler.post(() -> {
                photoList.addAll(loadedPhotos); // 기존 리스트에 데이터 추가
                adapter.notifyDataSetChanged(); // 어댑터 갱신 -> 갤러리에 사진 표시
                Toast.makeText(MainActivity.this, photoList.size() + "개의 사진을 로드했습니다. (GPS 정보 포함)", Toast.LENGTH_SHORT).show();
            });
        });
    }

    /**
     * GalleryAdapter.OnItemClickListener 구현 (1.1 이미지 선택 처리)
     */
    @Override
    public void onItemClick(PhotoItem item) {
        // 갤러리 아이템 선택 시 상세 화면(DetailActivity)으로 이동

        Intent detailIntent = new Intent(this, DetailActivity.class);

        // PhotoItem의 핵심 정보를 Intent에 담아 전달
        detailIntent.putExtra("photo_id", item.getId());
        detailIntent.putExtra("photo_uri", item.getContentUri());
        detailIntent.putExtra("latitude", item.getLatitude());
        detailIntent.putExtra("longitude", item.getLongitude());

        // 현재는 ID, Uri, GPS 정보만 전달합니다.

        startActivity(detailIntent);
    }
    /**
     * 10.2 액션바에 메뉴 표시 (메뉴 인플레이트)
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    /**
     * 10.3 메뉴 클릭 이벤트 처리
     */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {

        // Android ID 대신 resource ID를 직접 사용합니다.
        if (item.getItemId() == R.id.action_view_map) {
            // '전체 사진 지도 보기' 클릭 시 MapActivity로 이동
            goToGlobalMap();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    /**
     * 전체 사진 지도로 이동하는 로직 (MapActivity 호출)
     */
    private void goToGlobalMap() {
        // MapActivity로 이동 (전체 사진을 표시하도록 인텐트 플래그 없이 이동)
        // MapActivity는 GPS 정보가 전달되지 않으면 전체 갤러리 데이터를 사용하도록 구현할 예정입니다.

        Intent mapIntent = new Intent(this, MapActivity.class);

        // NOTE: MapActivity는 이 인텐트에 GPS 정보(latitude/longitude)가 없으면,
        // 모든 PhotoItem 목록을 가져와 지도에 마커를 찍는 '전체 보기 모드'로 작동하도록 설계할 것입니다.

        startActivity(mapIntent);

        Toast.makeText(this, "전체 사진 지도 보기로 이동합니다.", Toast.LENGTH_SHORT).show();
    }
}