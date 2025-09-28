package com.example.photomanager.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.photomanager.R;
import com.example.photomanager.model.PhotoItem;

import java.util.List;

public class GalleryAdapter extends RecyclerView.Adapter<GalleryAdapter.GalleryViewHolder> {

    private final Context context;
    private final List<PhotoItem> photoList;
    private final OnItemClickListener listener;

    // 아이템 클릭 리스너 인터페이스 정의
    public interface OnItemClickListener {
        void onItemClick(PhotoItem item);
    }

    public GalleryAdapter(Context context, List<PhotoItem> photoList, OnItemClickListener listener) {
        this.context = context;
        this.photoList = photoList;
        this.listener = listener;
    }

    // ViewHolder 생성 (RecyclerView의 각 아이템 뷰를 생성)
    @NonNull
    @Override
    public GalleryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // 'gallery_item_layout.xml' 파일이 필요합니다. (다음 단계에서 추가 검토 예정)
        View view = LayoutInflater.from(context).inflate(R.layout.gallery_item_layout, parent, false);
        return new GalleryViewHolder(view);
    }

    // 데이터를 ViewHolder에 바인딩 (실제 이미지 로드)
    @Override
    public void onBindViewHolder(@NonNull GalleryViewHolder holder, int position) {
        final PhotoItem item = photoList.get(position);

        // Glide를 사용하여 썸네일 로드 (1.1 기능 구현)
        Glide.with(context)
                .load(item.getContentUri()) // PhotoItem의 Content URI 사용
                .centerCrop()
                .placeholder(android.R.drawable.ic_menu_gallery) // 시스템 갤러리 아이콘
                .into(holder.imageView);

        // 아이템 클릭 이벤트 설정
        holder.itemView.setOnClickListener(v -> {
            listener.onItemClick(item); // 1.1 이미지 선택시 상세 화면으로 이동
        });
    }

    @Override
    public int getItemCount() {
        return photoList.size();
    }

    // ViewHolder 클래스 정의
    public static class GalleryViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        public GalleryViewHolder(@NonNull View itemView) {
            super(itemView);
            // 'gallery_item_layout.xml'에 정의된 ImageView ID가 'imageView_thumbnail'이라고 가정
            imageView = itemView.findViewById(R.id.imageView_thumbnail);

            // 이미지 뷰의 크기를 화면 크기에 맞게 조정 (예: 3열 그리드 기준)
            int size = itemView.getContext().getResources().getDisplayMetrics().widthPixels / 3;
            imageView.getLayoutParams().height = size;
            imageView.getLayoutParams().width = size;
        }
    }
}