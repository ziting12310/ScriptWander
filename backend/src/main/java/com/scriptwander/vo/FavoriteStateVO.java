package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收藏状态与总数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteStateVO {

    private Boolean favorited;

    private Integer favoriteCount;
}
