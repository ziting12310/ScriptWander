package com.scriptwander.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scriptwander.entity.Location;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface LocationMapper extends BaseMapper<Location> {

    @Select("""
            SELECT l.* FROM location l
            JOIN location_work lw ON lw.location_id = l.id
            WHERE lw.work_id = #{workId} AND l.status = 1
            ORDER BY l.checkin_count DESC, l.id DESC
            """)
    List<Location> selectOnlineByWork(@Param("workId") Long workId);

    @Select("""
            SELECT l.* FROM location l
            WHERE l.status = 1
              AND l.latitude BETWEEN #{minLat} AND #{maxLat}
              AND l.longitude BETWEEN #{minLng} AND #{maxLng}
            LIMIT 500
            """)
    List<Location> selectInBox(@Param("minLat") double minLat,
                               @Param("maxLat") double maxLat,
                               @Param("minLng") double minLng,
                               @Param("maxLng") double maxLng);

    @Select("""
            SELECT l.* FROM location l
            WHERE l.status = 1
            ORDER BY l.checkin_count DESC, l.hotness DESC, l.id DESC
            LIMIT #{limit}
            """)
    List<Location> selectHot(@Param("limit") int limit);

    @Select("""
            SELECT COUNT(*) FROM location_work lw
            JOIN location l ON l.id = lw.location_id AND l.status = 1
            WHERE lw.work_id = #{workId}
            """)
    long countOnlineByWork(@Param("workId") Long workId);
}
