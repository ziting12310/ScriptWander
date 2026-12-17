package com.scriptwander.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 投稿提交入参
 */
@Data
public class SubmitRequest {

    @NotNull(message = "作品不能为空")
    private Long workId;

    @NotBlank(message = "点位名称不能为空")
    @Size(max = 64, message = "点位名称不能超过 64 字")
    private String name;

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90", message = "纬度范围应为 -90 ~ 90")
    @DecimalMax(value = "90", message = "纬度范围应为 -90 ~ 90")
    private BigDecimal latitude;

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180", message = "经度范围应为 -180 ~ 180")
    @DecimalMax(value = "180", message = "经度范围应为 -180 ~ 180")
    private BigDecimal longitude;

    @NotBlank(message = "投稿理由不能为空")
    @Size(max = 500, message = "投稿理由不能超过 500 字")
    private String reason;

    @Size(max = 2000, message = "描述不能超过 2000 字")
    private String description;

    @NotEmpty(message = "请至少上传一张佐证图")
    @Size(max = 5, message = "最多上传 5 张佐证图")
    private List<@NotBlank(message = "图片地址不能为空") String> images;

    /**
     * 疑似重复提示后，用户确认仍要提交时置为 true
     */
    private Boolean confirmDuplicate;
}
