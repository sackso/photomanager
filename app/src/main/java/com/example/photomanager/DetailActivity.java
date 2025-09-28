package com.example.photomanager;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.photomanager.database.AppDatabase;
import com.example.photomanager.database.DescriptionDao;
import com.example.photomanager.database.DescriptionEntity;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DetailActivity extends AppCompatActivity {

    private static final String TAG = "DetailActivity";

    private ImageView imageViewFull;
    private EditText editTextDescription;
    private Button buttonSave;
    private Button buttonMap;

    // 전달받은 이미지 정보
    private long currentPhotoId;
    private Uri currentPhotoUri;
    private double currentLatitude;
    private double currentLongitude;

    // Room DB 관련 객체
    private DescriptionDao descriptionDao;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView textViewAddress; // 새로 추가

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        // Room DB 초기화
        AppDatabase db = AppDatabase.getDatabase(this);
        descriptionDao = db.descriptionDao();

        // UI 컴포넌트 초기화
        imageViewFull = findViewById(R.id.imageView_full);
        editTextDescription = findViewById(R.id.editText_description);
        buttonSave = findViewById(R.id.button_save);
        buttonMap = findViewById(R.id.button_map);
        textViewAddress = findViewById(R.id.textView_address); // TextView 초기화

        // 갤러리에서 전달된 데이터 받기
        getPhotoDataFromIntent();

        // 이미지 로드 및 기존 설명 로드
        if (currentPhotoUri != null) {
            Glide.with(this).load(currentPhotoUri).into(imageViewFull);
            loadDescription();

            // 12.2 Geocoder 주소 변환 로직 실행
            if (currentLatitude != 0.0 || currentLongitude != 0.0) {
                buttonMap.setEnabled(true);
                getAddressFromGps(currentLatitude, currentLongitude);
            } else {
                buttonMap.setEnabled(false);
                textViewAddress.setText("주소: 위치 정보 없음");
            }

        } else {
            Toast.makeText(this, "이미지 정보를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // GPS 정보 확인 후 지도 버튼 활성화 (2.1 기능)
        if (currentLatitude != 0.0 || currentLongitude != 0.0) {
            buttonMap.setEnabled(true);
        }

        // 1.3 설명 저장 버튼 리스너
        buttonSave.setOnClickListener(v -> saveDescription());

        // 2.1 지도 보기 버튼 리스너 (지도 화면(B)으로 이동)
        buttonMap.setOnClickListener(v -> goToMap());
    }

    private void getPhotoDataFromIntent() {
        Intent intent = getIntent();
        if (intent != null) {
            currentPhotoId = intent.getLongExtra("photo_id", -1);
            currentPhotoUri = intent.getParcelableExtra("photo_uri");
            currentLatitude = intent.getDoubleExtra("latitude", 0.0);
            currentLongitude = intent.getDoubleExtra("longitude", 0.0);
        }
    }

    /**
     * 7.3.2 기존 설명 로드 로직 (비동기)
     */
    private void loadDescription() {
        if (currentPhotoId == -1) return;

        executorService.execute(() -> {
            // DB에서 해당 이미지 ID의 설명을 조회
            final DescriptionEntity entity = descriptionDao.getDescriptionByPhotoId(currentPhotoId);

            // UI 스레드로 결과 전달
            mainHandler.post(() -> {
                if (entity != null) {
                    editTextDescription.setText(entity.getDescriptionText());
                    Log.d(TAG, "설명 로드 완료: " + entity.getDescriptionText());
                } else {
                    editTextDescription.setHint("새로운 설명을 입력하세요.");
                }
            });
        });
    }

    /**
     * 7.3.3 설명 저장 로직 (비동기)
     */
    private void saveDescription() {
        if (currentPhotoId == -1) return;

        String description = editTextDescription.getText().toString().trim();
        if (description.isEmpty()) {
            Toast.makeText(this, "설명을 입력해주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        executorService.execute(() -> {
            // 새 엔티티 생성 또는 기존 엔티티 업데이트 (DescriptionEntity 생성자 사용)
            DescriptionEntity newEntity = new DescriptionEntity(currentPhotoId, description);

            // DB에 삽입 또는 업데이트 (OnConflictStrategy.REPLACE 설정에 따름)
            long result = descriptionDao.insert(newEntity);

            // UI 스레드로 결과 전달
            mainHandler.post(() -> {
                if (result > 0) {
                    Toast.makeText(DetailActivity.this, "설명이 성공적으로 저장되었습니다.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(DetailActivity.this, "설명 저장에 실패했습니다.", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    /**
     * 2.1 지도 이동 로직 (B 화면으로 인텐트 전송)
     */
    private void goToMap() {
        if (currentLatitude == 0.0 && currentLongitude == 0.0) {
            Toast.makeText(this, "저장된 GPS 정보가 없습니다.", Toast.LENGTH_SHORT).show();
            return;
        }

        // MapActivity로 GPS 정보 전달
        Intent mapIntent = new Intent(this, MapActivity.class);
        mapIntent.putExtra("latitude", currentLatitude);
        mapIntent.putExtra("longitude", currentLongitude);
        startActivity(mapIntent);
    }

    // 액티비티 종료 시 ExecutorService 종료 (선택 사항이지만 안전함)
    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdownNow();
    }
    /**
     * 12.2 Geocoder를 사용하여 GPS 좌표를 주소로 변환 (비동기)
     */
    private void getAddressFromGps(double latitude, double longitude) {
        executorService.execute(() -> {
            Geocoder geocoder = new Geocoder(this, Locale.KOREA); // 한국어 주소 변환
            String resultAddress = "주소: 변환 실패";

            try {
                // 최대 1개의 주소만 요청
                List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);

                if (addresses != null && !addresses.isEmpty()) {
                    Address returnedAddress = addresses.get(0);
                    // 간결한 주소 문자열 생성 (예: 도로명 주소 또는 간단한 시/도 + 상세 주소)
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i <= returnedAddress.getMaxAddressLineIndex(); i++) {
                        sb.append(returnedAddress.getAddressLine(i)).append("\n");
                    }
                    resultAddress = "주소: " + sb.toString().trim();
                }
            } catch (IOException e) {
                Log.e(TAG, "Geocoder Error: 네트워크 또는 Geocoder 서비스 오류", e);
                resultAddress = "주소: 네트워크 오류 (재시도 필요)";
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Geocoder Error: 잘못된 위도/경도 값", e);
                resultAddress = "주소: 잘못된 GPS 값";
            }

            final String finalAddress = resultAddress;

            // UI 스레드로 결과 전달
            mainHandler.post(() -> {
                textViewAddress.setText(finalAddress);
            });
        });
    }
}