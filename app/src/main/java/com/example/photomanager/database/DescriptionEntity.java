package com.example.photomanager.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

// Room 데이터베이스의 테이블 정의
@Entity(tableName = "photo_descriptions")
public class DescriptionEntity {

    // 주 키 (자동 생성)
    @PrimaryKey(autoGenerate = true)
    private long id;

    // 설명을 연결할 PhotoItem의 고유 ID (Content ID)
    private long photoItemId;

    // 사용자가 입력한 설명 (1.2 기능 구현)
    private String descriptionText;

    // 생성자 (Room이 사용)
    public DescriptionEntity(long photoItemId, String descriptionText) {
        this.photoItemId = photoItemId;
        this.descriptionText = descriptionText;
    }

    // Getter and Setter
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPhotoItemId() { return photoItemId; }
    public void setPhotoItemId(long photoItemId) { this.photoItemId = photoItemId; }
    public String getDescriptionText() { return descriptionText; }
    public void setDescriptionText(String descriptionText) { this.descriptionText = descriptionText; }
}