package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public class SubmissionDtos {

    public record SubmissionReq(
            @NotNull(message = "所属作品不能为空") Long workId,
            @NotBlank(message = "点位名称不能为空") String name,
            @NotNull(message = "纬度不能为空") BigDecimal latitude,
            @NotNull(message = "经度不能为空") BigDecimal longitude,
            @NotBlank(message = "投稿理由不能为空") String reason,
            String description,
            @Size(min = 1, max = 5, message = "佐证图片需 1~5 张") List<String> images) {
    }
}
