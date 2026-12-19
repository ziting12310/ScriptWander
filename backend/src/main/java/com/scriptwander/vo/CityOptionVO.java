package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 城市筛选选项：城市 + 所属省份 + 该城市上线点位数，供筛选抽屉按省份分组渲染
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CityOptionVO {

    /** 城市名，如「湘西」「南京」 */
    private String city;

    /** 所属省份 / 直辖市，如「湖南」「江苏」 */
    private String province;

    /** 该城市的上线点位数 */
    private Long count;
}
