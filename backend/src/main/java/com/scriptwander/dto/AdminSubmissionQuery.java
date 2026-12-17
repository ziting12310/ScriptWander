package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 审核队列查询参数（status 默认 0 待审核）
 */
@Getter
@Setter
public class AdminSubmissionQuery extends PageQuery {

    private Integer status;

    private Long workId;

    private String keyword;
}
