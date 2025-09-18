package com.reservation.mapper;

import com.reservation.entity.ReviewImage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReviewImageMapper {

    /**
     * 批量插入评价图片
     * @param reviewImages
     */
    @Insert("<script>" +
            "INSERT INTO review_image (review_id, image_url, created_at) VALUES " +
            "<foreach collection='list' item='image' separator=','>" +
            "(#{image.reviewId}, #{image.imageUrl}, NOW())" +
            "</foreach>" +
            "</script>")
    void batchInsert(List<ReviewImage> reviewImages);

    /**
     * 根据多个评价ID，一次性查询出所有关联的图片
     * @param reviewIds 评价ID列表
     * @return
     */
    List<ReviewImage> findByReviewIds(@Param("reviewIds") List<Long> reviewIds);
}