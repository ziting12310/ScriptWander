package com.scriptwander.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 作品详情：含上线点位摘要
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class WorkDetailVO extends WorkVO {

    private List<LocationBriefVO> locations;
}
