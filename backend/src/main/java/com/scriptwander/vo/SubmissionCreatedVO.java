package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 投稿创建结果
 */
@Data
@AllArgsConstructor
public class SubmissionCreatedVO {

    private Long id;

    private Integer status;

    private LocalDateTime createdAt;
}
