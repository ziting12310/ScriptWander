package com.scriptwander.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审核意见（通过时可选，拒绝时必填）
 */
@Data
public class ReviewCommentRequest {

    @Size(max = 500, message = "审核意见不能超过 500 字")
    private String comment;
}
