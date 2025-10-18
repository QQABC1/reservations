package com.reservation.service.impl;

import com.aliyun.oss.OSS;
import com.reservation.dto.request.ReviewSubmitRequest;
import com.reservation.entity.HotelReview;
import com.reservation.entity.Order;
import com.reservation.entity.ReviewImage;
import com.reservation.enums.OrderStatusEnum;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.HotelReviewMapper;
import com.reservation.mapper.OrderMapper;
import com.reservation.mapper.ReviewImageMapper;
import com.reservation.service.ReviewService;
import com.reservation.utils.BaseContext;
import com.reservation.vo.ReviewListVO;
import com.reservation.vo.ReviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReviewServiceImpl implements ReviewService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private HotelReviewMapper hotelReviewMapper;

    @Autowired
    private ReviewImageMapper reviewImageMapper;


    // 注入通过 OssConfig 创建的 OSS Bean
    @Autowired
    private OSS ossClient;

    // 从 application.yml 注入配置
    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;

    @Value("${aliyun.oss.url-prefix}")
    private String urlPrefix;


    /**
     * 使用阿里云OSS实现图片上传
     * @param files 上传的文件数组
     * @return 图片在OSS上的可访问URL列表
     * @throws IOException
     */
    @Override
    public List<String> uploadImages(MultipartFile[] files) throws IOException {
        if (files == null || files.length == 0) {
            throw new BusinessException("上传文件不能为空");
        }

        List<String> imageUrls = new ArrayList<>();

        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                continue; // 跳过空文件
            }

            // 1. 文件校验 (逻辑保持不变)
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || !(originalFilename.endsWith(".jpg") || originalFilename.endsWith(".png") || originalFilename.endsWith(".jpeg"))) {
                throw new BusinessException("文件格式不正确，仅支持 jpg, png, jpeg");
            }
            if (file.getSize() > 5 * 1024 * 1024) { // 5MB
                throw new BusinessException("文件大小不能超过5MB");
            }

            // 2. 生成唯一文件名 (逻辑保持不变)
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            // 为了更好的管理，可以加上日期路径，例如 "images/2025/10/18/"
            String newFileName = "images/" + UUID.randomUUID().toString() + fileExtension;

            try (InputStream inputStream = file.getInputStream()) {
                // 3. 上传文件到OSS
                // 参数：Bucket名称, 文件在Bucket中的完整路径名, 文件输入流
                ossClient.putObject(bucketName, newFileName, inputStream);
            } catch (Exception e) {
                // 记录详细日志
                // log.error("OSS文件上传失败", e);
                throw new IOException("文件上传到云存储失败，请稍后重试", e);
            }

            // 4. 拼接可访问的URL并添加到列表
            String accessibleUrl = urlPrefix + newFileName;
            imageUrls.add(accessibleUrl);
        }

        return imageUrls;
    }

    @Override
    @Transactional // 开启数据库事务
    public void submitReview(Long orderId, ReviewSubmitRequest request) {
        // 0. 获取当前登录用户ID
        Integer currentUserId = BaseContext.getCurrentId();

        // 1. 权限与状态校验
        Order order = orderMapper.findOrderById(orderId.intValue());
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!order.getUserId().equals(currentUserId)) {
            throw new BusinessException("无权评价他人订单");
        }
        if (!order.getStatus().name().equals("COMPLETED")) {
            throw new BusinessException("只有已完成的订单才能评价");
        }

        // 2. 重复性校验
        int count = hotelReviewMapper.countByOrderId(orderId);
        if (count > 0) {
            throw new BusinessException("该订单已经评价过，请勿重复提交");
        }

        // 3. 数据入库 - 插入评价主表
        HotelReview hotelReview = new HotelReview();
        hotelReview.setOrderId(orderId);
        hotelReview.setUserId(currentUserId.intValue()); // 注意类型转换
        hotelReview.setHotelId((long)order.getHotelId());
        hotelReview.setRating(request.getRating());
        hotelReview.setContent(request.getContent());

        hotelReviewMapper.insert(hotelReview);

        // 4. 数据入库 - 批量插入评价图片表
        Long newReviewId = hotelReview.getId(); // 获取回填的自增ID
        List<String> imageUrls = request.getImageUrls();

        if (imageUrls != null && !imageUrls.isEmpty()) {
            List<ReviewImage> reviewImages = imageUrls.stream().map(url -> {
                ReviewImage image = new ReviewImage();
                image.setReviewId(newReviewId);
                image.setImageUrl(url);
                return image;
            }).collect(Collectors.toList());

            reviewImageMapper.batchInsert(reviewImages);
        }
    }

    @Override
    public ReviewListVO getReviewsByHotelId(Long hotelId, Integer page, Integer pageSize) {
        // 1. 参数处理
        if (page == null || page < 1) page = 1;
        if (pageSize == null || pageSize < 1) pageSize = 10;
        Integer offset = (page - 1) * pageSize;

        // 2. 查询评价总数
        Long total = hotelReviewMapper.countByHotelId(hotelId);
        if (total == 0) {
            return new ReviewListVO(0L, Collections.emptyList());
        }

        // 3. 分页查询评价主体和用户信息 (一次 JOIN 查询)
        List<ReviewVO> reviews = hotelReviewMapper.findReviewsWithUserByHotelId(hotelId.intValue(), offset, pageSize);
        if (reviews.isEmpty()) {
            return new ReviewListVO(total, Collections.emptyList());
        }

        // 4. 高效查询并聚合图片信息 (解决 N+1 问题)
        // 4.1 提取所有评价的ID
        List<Long> reviewIds = reviews.stream().map(ReviewVO::getReviewId).collect(Collectors.toList());

        // 4.2 使用 IN (...) 一次性查询出所有相关的图片
        List<ReviewImage> images = reviewImageMapper.findByReviewIds(reviewIds);

        // 4.3 将图片按 review_id 分组，方便匹配
        Map<Long, List<String>> imageMap = images.stream()
                .collect(Collectors.groupingBy(
                        ReviewImage::getReviewId,
                        Collectors.mapping(ReviewImage::getImageUrl, Collectors.toList())
                ));

        // 4.4 将图片列表设置到对应的评价VO中
        reviews.forEach(review -> review.setImages(imageMap.getOrDefault(review.getReviewId(), Collections.emptyList())));

        // 5. 组装并返回最终结果
        return new ReviewListVO(total, reviews);
    }
}