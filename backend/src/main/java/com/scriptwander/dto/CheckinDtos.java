package com.scriptwander.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

public class CheckinDtos {

    public record CheckinReq(
            @Size(max = 500, message = "感想不超过 500 字") String content,
            @Size(min = 1, max = 5, message = "现场照片需 1~5 张") List<String> images) {
    }
}
