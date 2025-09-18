package com.reservation.service;

import com.reservation.dto.request.ReviewSubmitRequest;
import com.reservation.vo.ReviewListVO;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

public interface ReviewService {

    /**
     * 上传评价图片
     * @param files 上传的文件列表
     * @return 图片可访问的URL列表
     */
    List<String> uploadImages(MultipartFile[] files) throws IOException;

    /**
     * 提交评价
     * @param orderId 订单ID
     * @param request 评价内容
     */
    void submitReview(Long orderId, ReviewSubmitRequest request);

    /**
     * 获取酒店的评价列表（分页）
     * @param hotelId
     * @param page
     * @param pageSize
     * @return
     */
    ReviewListVO getReviewsByHotelId(Long hotelId, Integer page, Integer pageSize);
}