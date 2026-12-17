package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 打卡人摘要
 */
@Data
@AllArgsConstructor
public class CheckinUserVO {

    private Long id;

    private String username;

    private String avatarUrl;
}
