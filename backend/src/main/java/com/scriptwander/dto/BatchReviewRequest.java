package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 批量审核入参
 */
@Data
public class BatchReviewRequest {

    @NotEmpty(message = "请选择要审核的投稿")
    private List<Long> ids;

    @NotBlank(message = "审核动作不能为空")
    private String action;

    @Size(max = 500, message = "审核意见不能超过 500 字")
    private String comment;
}
