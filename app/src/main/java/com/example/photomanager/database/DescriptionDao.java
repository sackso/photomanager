package com.example.photomanager.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface DescriptionDao {

    // 설명 저장 및 업데이트 (1.3 기능 구현)
    // REPLACE 전략은 photoItemId가 같은 데이터가 있으면 덮어씁니다.
    // 주의: 실제 앱에서는 UPDATE 또는 INSERT를 명시적으로 구분하는 것이 더 안전합니다.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(DescriptionEntity entity);

    // 특정 이미지 ID에 대한 설명 조회 (1.3 기능 구현)
    @Query("SELECT * FROM photo_descriptions WHERE photoItemId = :photoId LIMIT 1")
    DescriptionEntity getDescriptionByPhotoId(long photoId);
}