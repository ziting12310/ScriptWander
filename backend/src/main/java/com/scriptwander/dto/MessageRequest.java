package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 留言入参（C 档）
 */
@Data
public class MessageRequest {

    @NotBlank(message = "留言内容不能为空")
    @Size(max = 300, message = "留言不能超过 300 字")
    private String content;
}
