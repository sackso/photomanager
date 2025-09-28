package com.example.photomanager;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;

import com.example.photomanager.model.PhotoItem;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "MapActivity";
    private static final int REQUEST_CODE_PERMISSIONS = 200; // MapActivity 전용 권한 코드

    private GoogleMap googleMap;

    // 모드 결정 변수: true면 전체 보기 모드 (A -> B), false면 단일 보기 모드 (C -> B)
    private boolean isGlobalMode = true;

    // 단일 보기 모드 데이터
    private double singleLatitude = 0.0;
    private double singleLongitude = 0.0;

    // 전체 보기 모드 데이터
    private List<PhotoItem> allPhotosWithGps = new ArrayList<>();

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        // 11.1 모드 결정: Intent를 확인하여 단일 보기인지 전체 보기인지 판단
        singleLatitude = getIntent().getDoubleExtra("latitude", 0.0);
        singleLongitude = getIntent().getDoubleExtra("longitude", 0.0);

        // GPS 정보가 전달되면 단일 모드, 아니면 전체 모드
        isGlobalMode = (singleLatitude == 0.0 && singleLongitude == 0.0);

        // Map Fragment 초기화
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    // ... (onCreate 이후 MapFragment가 준비되면 onMapReady 호출)

    /**
     * 11.3 지도 표시 및 마커 로직 구현
     */
    @Override
    public void onMapReady(GoogleMap googleMap) {
        this.googleMap = googleMap;

        if (isGlobalMode) {
            // 전체 보기 모드: 모든 사진의 GPS를 로드하고 마커 표시
            checkAndRequestPermissionsForGlobalMap();
        } else {
            // 단일 보기 모드: 전달받은 단일 위치에 마커 표시 (기존 8.3 로직)
            showSingleMarker();
        }
    }

    /**
     * 단일 마커 표시 로직 (8.3 기존 로직)
     */
    private void showSingleMarker() {
        LatLng location = new LatLng(singleLatitude, singleLongitude);

        googleMap.addMarker(new MarkerOptions()
                .position(location)
                .title("선택된 사진 위치"));

        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(location, 15));
    }


    /**
     * 전체 보기 모드를 위한 권한 확인 및 요청 (MainActivity와 동일 로직)
     */
    private void checkAndRequestPermissionsForGlobalMap() {
        String permission = android.os.Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{permission}, REQUEST_CODE_PERMISSIONS);
        } else {
            loadAllGpsData(); // 11.2 전체 GPS 데이터 로드 시작
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadAllGpsData();
            } else {
                Toast.makeText(this, "사진 접근 권한이 거부되어 전체 지도를 볼 수 없습니다.", Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * 11.2 전체 GPS 데이터 로드 로직 (비동기, MainActivity 로직 재사용)
     */
    private void loadAllGpsData() {
        Toast.makeText(this, "전체 사진의 위치 데이터를 로드 중입니다...", Toast.LENGTH_SHORT).show();

        executorService.execute(() -> {
            List<PhotoItem> loadedGpsItems = new ArrayList<>();
            Uri collectionUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;

            // PhotoItem 로딩에 필요한 최소한의 데이터만 쿼리
            String[] projection = new String[]{
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.DATA,
            };

            try (Cursor cursor = getContentResolver().query(collectionUri, projection, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                    int dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);

                    do {
                        long id = cursor.getLong(idColumn);
                        String dataPath = cursor.getString(dataColumn);
                        Uri contentUri = ContentUris.withAppendedId(collectionUri, id);

                        double latitude = 0.0;
                        double longitude = 0.0;

                        // ExifInterface를 사용한 GPS 정보 추출 (오래 걸릴 수 있음)
                        try {
                            ExifInterface exifInterface = new ExifInterface(dataPath);
                            float[] latLong = new float[2];
                            boolean hasLatLong = exifInterface.getLatLong(latLong);

                            if (hasLatLong) {
                                latitude = (double) latLong[0];
                                longitude = (double) latLong[1];
                                // GPS 정보가 있는 사진만 리스트에 추가
                                loadedGpsItems.add(new PhotoItem(id, dataPath, contentUri, latitude, longitude));
                            }
                        } catch (IOException e) {
                            Log.e(TAG, "ExifInterface error: " + e.getMessage());
                        }
                    } while (cursor.moveToNext());
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading GPS data: " + e.getMessage());
            }

            // UI 스레드로 결과 전달
            mainHandler.post(() -> {
                allPhotosWithGps.clear();
                allPhotosWithGps.addAll(loadedGpsItems);

                if (allPhotosWithGps.isEmpty()) {
                    Toast.makeText(MapActivity.this, "위치 정보가 포함된 사진이 없습니다.", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(MapActivity.this, allPhotosWithGps.size() + "개의 위치를 지도에 표시합니다.", Toast.LENGTH_SHORT).show();
                    showAllMarkers(); // 11.3 모든 마커 표시
                }
            });
        });
    }

    /**
     * 11.3 로드된 모든 GPS 위치에 마커를 표시하고 카메라 이동
     */
    private void showAllMarkers() {
        if (googleMap == null || allPhotosWithGps.isEmpty()) return;

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        boolean hasMarkers = false;

        for (PhotoItem item : allPhotosWithGps) {
            LatLng location = new LatLng(item.getLatitude(), item.getLongitude());

            // 마커 추가
            googleMap.addMarker(new MarkerOptions()
                    .position(location)
                    .title("사진 ID: " + item.getId()));

            // 카메라 영역 계산을 위해 builder에 위치 추가
            builder.include(location);
            hasMarkers = true;
        }

        if (hasMarkers) {
            // 모든 마커를 포함하는 영역으로 지도 카메라 이동
            LatLngBounds bounds = builder.build();
            int padding = 100; // 지도의 패딩 (픽셀 단위)
            googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdownNow(); // 백그라운드 스레드 정리
    }
}