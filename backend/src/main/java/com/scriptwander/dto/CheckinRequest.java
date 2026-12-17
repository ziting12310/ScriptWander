package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 打卡入参
 */
@Data
public class CheckinRequest {

    @Size(max = 500, message = "打卡感想不能超过 500 字")
    private String content;

    @NotEmpty(message = "请至少上传一张现场图片")
    @Size(max = 5, message = "最多上传 5 张现场图片")
    private List<@NotBlank(message = "图片地址不能为空") String> images;
}
