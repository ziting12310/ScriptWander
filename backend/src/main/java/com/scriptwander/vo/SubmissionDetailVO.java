package com.scriptwander.vo;

import com.scriptwander.entity.Submission;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 投稿详情
 */
@Data
public class SubmissionDetailVO {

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

    private String reviewerName;

    private LocalDateTime reviewedAt;

    public static SubmissionDetailVO of(Submission submission, String workTitle,
                                        List<String> images, String reviewerName) {
        SubmissionDetailVO vo = new SubmissionDetailVO();
        vo.id = submission.getId();
        vo.workId = submission.getWorkId();
        vo.workTitle = workTitle;
        vo.name = submission.getName();
        vo.latitude = submission.getLatitude();
        vo.longitude = submission.getLongitude();
        vo.reason = submission.getReason();
        vo.description = submission.getDescription();
        vo.status = submission.getStatus();
        vo.reviewComment = submission.getReviewComment();
        vo.createdAt = submission.getCreatedAt();
        vo.images = images;
        vo.reviewerName = reviewerName;
        vo.reviewedAt = submission.getReviewedAt();
        return vo;
    }
}
