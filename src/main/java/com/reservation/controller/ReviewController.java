package com.reservation.controller;

import com.reservation.dto.request.ReviewSubmitRequest;
import com.reservation.service.ReviewService;
import com.reservation.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.reservation.vo.ReviewListVO;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    /**
     * 图片上传接口
     * @param files 注意 @RequestParam("files") 必须和前端上传时的字段名一致
     * @return
     */
    @PostMapping("/images/upload")
    public Result<Map<String, List<String>>> uploadImages(@RequestParam("files") MultipartFile[] files) {
        try {
            List<String> imageUrls = reviewService.uploadImages(files);
            Map<String, List<String>> data = new HashMap<>();
            data.put("imageUrls", imageUrls);
            return Result.success("图片上传成功", data);
        } catch (IOException e) {
            // 可以记录更详细的日志
            return Result.error("文件上传失败，请稍后再试");
        }
        // BusinessException 会被 GlobalExceptionHandler 捕获，这里不用再 try-catch
    }
    @PostMapping("/orders/{orderId}")
    // 使用 @ResponseStatus(HttpStatus.CREATED) 来返回 201 状态码
    public Result<Void> submitReview(@PathVariable Long orderId, @RequestBody ReviewSubmitRequest request) {
        reviewService.submitReview(orderId, request);
        return Result.success("评价发布成功");
    }

    /**
     * 获取酒店评价列表接口
     * @param hotelId
     * @param page
     * @param pageSize
     * @return
     */
    @GetMapping("/{hotelId}")
    public Result<ReviewListVO> getReviews(
            @PathVariable Long hotelId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize
    ) {
        ReviewListVO reviewList = reviewService.getReviewsByHotelId(hotelId, page, pageSize);
        return Result.success("查询成功", reviewList);
    }
}