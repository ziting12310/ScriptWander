package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 作品新增 / 编辑入参（管理端）
 */
@Data
public class WorkRequest {

    @NotBlank(message = "书名不能为空")
    @Size(max = 128, message = "书名不能超过 128 字")
    private String title;

    @NotBlank(message = "作者不能为空")
    @Size(max = 64, message = "作者不能超过 64 字")
    private String author;

    @Size(max = 255, message = "封面地址不能超过 255 字")
    private String coverUrl;

    @Size(max = 2000, message = "简介不能超过 2000 字")
    private String summary;

    /**
     * 体裁：小说 / 散文 / 诗歌，留空默认小说
     */
    @Size(max = 16, message = "体裁不能超过 16 字")
    private String genre;
}
