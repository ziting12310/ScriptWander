package com.scriptwander;

import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.CheckinImageMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationTagMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.OperationLogMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.mapper.RouteStopMapper;
import com.scriptwander.mapper.SubmissionImageMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.TagMapper;
import com.scriptwander.mapper.WorkMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 持久层冒烟测试：验证数据源可用、实体与表映射一致
 */
@SpringBootTest
class MapperSmokeTest {

    @Autowired
    private AppUserMapper appUserMapper;
    @Autowired
    private WorkMapper workMapper;
    @Autowired
    private SubmissionMapper submissionMapper;
    @Autowired
    private SubmissionImageMapper submissionImageMapper;
    @Autowired
    private LocationMapper locationMapper;
    @Autowired
    private LocationWorkMapper locationWorkMapper;
    @Autowired
    private CheckinMapper checkinMapper;
    @Autowired
    private CheckinImageMapper checkinImageMapper;
    @Autowired
    private RouteMapper routeMapper;
    @Autowired
    private RouteStopMapper routeStopMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private TagMapper tagMapper;
    @Autowired
    private LocationTagMapper locationTagMapper;

    @Test
    void allTablesAreReachable() {
        assertEquals(0L, appUserMapper.selectCount(null));
        assertEquals(0L, workMapper.selectCount(null));
        assertEquals(0L, submissionMapper.selectCount(null));
        assertEquals(0L, submissionImageMapper.selectCount(null));
        assertEquals(0L, locationMapper.selectCount(null));
        assertEquals(0L, locationWorkMapper.selectCount(null));
        assertEquals(0L, checkinMapper.selectCount(null));
        assertEquals(0L, checkinImageMapper.selectCount(null));
        assertEquals(0L, routeMapper.selectCount(null));
        assertEquals(0L, routeStopMapper.selectCount(null));
        assertEquals(0L, operationLogMapper.selectCount(null));
        assertEquals(0L, tagMapper.selectCount(null));
        assertEquals(0L, locationTagMapper.selectCount(null));
    }
}
