package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端打卡列表查询参数（含已隐藏记录）
 */
@Getter
@Setter
public class AdminCheckinQuery extends PageQuery {

    /** 打卡内容或用户名关键字 */
    private String keyword;

    /** 1 正常 / 0 已隐藏，空为全部 */
    private Integer status;

    /** 可选：只看某个点位的打卡 */
    private Long locationId;
}
