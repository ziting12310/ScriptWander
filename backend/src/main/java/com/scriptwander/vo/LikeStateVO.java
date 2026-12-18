package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 点赞状态与总数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LikeStateVO {

    private Boolean liked;

    private Integer likeCount;
}
