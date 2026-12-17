package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 批量审核结果
 */
@Data
@AllArgsConstructor
public class BatchReviewVO {

    private int successCount;

    private List<Long> failIds;
}
