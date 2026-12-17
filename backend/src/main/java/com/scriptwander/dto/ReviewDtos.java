package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class ReviewDtos {

    public record ReviewReq(String comment) {
    }

    public record BatchReviewReq(
            @NotEmpty(message = "请选择待审核记录") List<Long> ids,
            @NotBlank(message = "审核动作不能为空") String action,
            String comment) {
    }

    public record RouteReviewReq(String comment) {
    }
}
