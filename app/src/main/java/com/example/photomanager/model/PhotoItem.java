package com.example.photomanager.model;

import android.net.Uri;

public class PhotoItem {
    // MediaStore에서 가져온 이미지의 고유 ID (Content Provider URI 생성에 사용)
    private long id;

    // 이미지 파일의 실제 경로 (ExifInterface를 통해 GPS 정보 추출에 사용)
    private String dataPath;

    // 이미지의 Content URI (Glide 로딩에 사용)
    private Uri contentUri;

    // GPS 정보 (위도, 지도에 핀 표시 시 사용)
    private double latitude;

    // GPS 정보 (경도, 지도에 핀 표시 시 사용)
    private double longitude;

    // 앱 내 DB(Room)에 저장된 설명 데이터의 ID (1.3 설명을 읽고 저장하는 기능의 연결 고리)
    private long descriptionId;

    // 생성자
    public PhotoItem(long id, String dataPath, Uri contentUri, double latitude, double longitude) {
        this.id = id;
        this.dataPath = dataPath;
        this.contentUri = contentUri;
        this.latitude = latitude;
        this.longitude = longitude;
        this.descriptionId = -1; // 초기값: 설명 데이터 없음
    }

    // Getter 및 Setter (필요한 경우만 제시합니다)

    public long getId() {
        return id;
    }

    public String getDataPath() {
        return dataPath;
    }

    public Uri getContentUri() {
        return contentUri;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setDescriptionId(long descriptionId) {
        this.descriptionId = descriptionId;
    }

    public long getDescriptionId() {
        return descriptionId;
    }
}