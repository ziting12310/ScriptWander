package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 投稿佐证图
 */
@Data
@TableName("submission_image")
public class SubmissionImage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long submissionId;

    private String url;

    private Integer sortOrder;

    private LocalDateTime createdAt;
}
