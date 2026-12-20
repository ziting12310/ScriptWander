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

import static org.junit.jupiter.api.Assertions.assertNotNull;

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

    /**
     * 只验证数据源可用、实体与表映射一致：13 张表都能执行 count 查询即通过。
     * 不假设库为空——演示数据存在时同样应当通过。
     */
    @Test
    void allTablesAreReachable() {
        assertNotNull(appUserMapper.selectCount(null));
        assertNotNull(workMapper.selectCount(null));
        assertNotNull(submissionMapper.selectCount(null));
        assertNotNull(submissionImageMapper.selectCount(null));
        assertNotNull(locationMapper.selectCount(null));
        assertNotNull(locationWorkMapper.selectCount(null));
        assertNotNull(checkinMapper.selectCount(null));
        assertNotNull(checkinImageMapper.selectCount(null));
        assertNotNull(routeMapper.selectCount(null));
        assertNotNull(routeStopMapper.selectCount(null));
        assertNotNull(operationLogMapper.selectCount(null));
        assertNotNull(tagMapper.selectCount(null));
        assertNotNull(locationTagMapper.selectCount(null));
    }
}
