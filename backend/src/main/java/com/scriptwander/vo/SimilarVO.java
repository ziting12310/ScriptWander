package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 相似点位（距离单位：米）
 */
@Data
@AllArgsConstructor
public class SimilarVO {

    private Long id;

    private String name;

    private Double distance;
}
