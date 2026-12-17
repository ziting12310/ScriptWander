package com.scriptwander.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 审核详情：完整投稿信息 + 投稿人 + 相似点位
 */
@Data
public class AdminSubmissionDetailVO {

    private Long id;

    private Long workId;

    private String workTitle;

    private String name;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String reason;

    private String description;

    private Integer status;

    private String reviewComment;

    private LocalDateTime createdAt;

    private List<String> images;

    private Long submitterId;

    private String submitterName;

    private String reviewerName;

    private LocalDateTime reviewedAt;

    private List<SimilarVO> similar;
}
