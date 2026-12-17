package com.scriptwander.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scriptwander.entity.Checkin;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface CheckinMapper extends BaseMapper<Checkin> {

    /**
     * 该书友已打卡过的点位（用于路线完成度聚合）
     */
    @Select("SELECT DISTINCT location_id FROM checkin WHERE user_id = #{userId} AND status = 1")
    List<Long> selectCheckedLocationIds(@Param("userId") Long userId);

    @Select("""
            SELECT DATE_FORMAT(checkin_time, '%Y-%m') AS month, COUNT(*) AS count
            FROM checkin
            WHERE status = 1 AND checkin_time >= DATE_SUB(CURDATE(), INTERVAL #{months} MONTH)
            GROUP BY DATE_FORMAT(checkin_time, '%Y-%m')
            ORDER BY month
            """)
    List<Map<String, Object>> selectMonthlyTrend(@Param("months") int months);
}
