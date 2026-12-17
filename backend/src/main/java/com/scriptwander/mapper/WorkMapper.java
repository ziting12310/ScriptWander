package com.scriptwander.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scriptwander.entity.Work;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface WorkMapper extends BaseMapper<Work> {

    /**
     * 热门作品：按下属上线点位的累计打卡次数排序
     */
    @Select("""
            SELECT w.* FROM work w
            WHERE w.status = 1
            ORDER BY (
                SELECT COALESCE(SUM(l.checkin_count), 0)
                FROM location_work lw
                JOIN location l ON l.id = lw.location_id AND l.status = 1
                WHERE lw.work_id = w.id
            ) DESC, w.id DESC
            LIMIT #{limit}
            """)
    List<Work> selectHot(@Param("limit") int limit);
}
