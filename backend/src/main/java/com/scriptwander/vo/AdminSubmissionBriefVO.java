package com.scriptwander.vo;

import com.scriptwander.entity.Submission;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核队列列表项
 */
@Data
public class AdminSubmissionBriefVO {

    private Long id;

    private String name;

    private String workTitle;

    private String submitterName;

    private Integer status;

    private LocalDateTime createdAt;

    public static AdminSubmissionBriefVO of(Submission submission, String workTitle, String submitterName) {
        AdminSubmissionBriefVO vo = new AdminSubmissionBriefVO();
        vo.id = submission.getId();
        vo.name = submission.getName();
        vo.workTitle = workTitle;
        vo.submitterName = submitterName;
        vo.status = submission.getStatus();
        vo.createdAt = submission.getCreatedAt();
        return vo;
    }
}
