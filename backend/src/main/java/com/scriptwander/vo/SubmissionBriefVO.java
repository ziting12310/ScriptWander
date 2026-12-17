package com.scriptwander.vo;

import com.scriptwander.entity.Submission;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 我的投稿列表项
 */
@Data
public class SubmissionBriefVO {

    private Long id;

    private String name;

    private String workTitle;

    private Integer status;

    private String reviewComment;

    private LocalDateTime createdAt;

    public static SubmissionBriefVO of(Submission submission, String workTitle) {
        SubmissionBriefVO vo = new SubmissionBriefVO();
        vo.id = submission.getId();
        vo.name = submission.getName();
        vo.workTitle = workTitle;
        vo.status = submission.getStatus();
        vo.reviewComment = submission.getReviewComment();
        vo.createdAt = submission.getCreatedAt();
        return vo;
    }
}
