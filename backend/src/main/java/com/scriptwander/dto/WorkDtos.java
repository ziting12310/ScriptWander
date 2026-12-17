package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;

public class WorkDtos {

    public record WorkReq(
            @NotBlank(message = "书名不能为空") String title,
            @NotBlank(message = "作者不能为空") String author,
            String summary,
            String coverUrl) {
    }
}
