package com.scriptwander.bootstrap;

import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.CheckinImage;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Route;
import com.scriptwander.entity.RouteStop;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.SubmissionImage;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.CheckinImageMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.mapper.RouteStopMapper;
import com.scriptwander.mapper.SubmissionImageMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.UserMapper;
import com.scriptwander.mapper.WorkMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 演示数据初始化：仅在 app_user 为空时执行，保证可重复启动
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserMapper userMapper;
    private final WorkMapper workMapper;
    private final LocationMapper locationMapper;
    private final LocationWorkMapper locationWorkMapper;
    private final RouteMapper routeMapper;
    private final RouteStopMapper routeStopMapper;
    private final CheckinMapper checkinMapper;
    private final CheckinImageMapper checkinImageMapper;
    private final SubmissionMapper submissionMapper;
    private final SubmissionImageMapper submissionImageMapper;
    private final String uploadDir;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    public DataSeeder(UserMapper userMapper, WorkMapper workMapper, LocationMapper locationMapper,
                      LocationWorkMapper locationWorkMapper, RouteMapper routeMapper, RouteStopMapper routeStopMapper,
                      CheckinMapper checkinMapper, CheckinImageMapper checkinImageMapper,
                      SubmissionMapper submissionMapper, SubmissionImageMapper submissionImageMapper,
                      @Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.userMapper = userMapper;
        this.workMapper = workMapper;
        this.locationMapper = locationMapper;
        this.locationWorkMapper = locationWorkMapper;
        this.routeMapper = routeMapper;
        this.routeStopMapper = routeStopMapper;
        this.checkinMapper = checkinMapper;
        this.checkinImageMapper = checkinImageMapper;
        this.submissionMapper = submissionMapper;
        this.submissionImageMapper = submissionImageMapper;
        this.uploadDir = uploadDir;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userMapper.selectCount(null) > 0) {
            log.info("检测到已有账号数据，跳过演示数据初始化");
            return;
        }
        log.info("开始初始化演示数据 ...");

        User admin = user("admin", "123456", "admin@scriptwander.cn", "ADMIN");
        User reader = user("reader", "123456", "reader@scriptwander.cn", "READER");
        User lin = user("linxiaoyu", "123456", "lin@scriptwander.cn", "READER");

        Work w1 = work("江南旧事", "沈砚秋", "一部以西湖为背景的连载小说，主角往返于湖畔旧宅与茶肆之间。", admin.getId());
        Work w2 = work("雾都列车", "陈屿", "一九三零年代上海，一列只在雾夜出现的列车串起六个人的命运。", admin.getId());
        Work w3 = work("北城旧梦", "顾长宁", "以南京城南为舞台的成长小说，旧街巷里藏着三代人的记忆。", admin.getId());

        List<Location> w1Locations = new ArrayList<>();
        w1Locations.add(location("断桥残雪", 30.2587, 120.1515, "开篇第一句就写在断桥边上等雪。", w1));
        w1Locations.add(location("平湖秋月", 30.2545, 120.1400, "主角与友人对坐赏月的临湖平台。", w1));
        w1Locations.add(location("苏堤春晓", 30.2410, 120.1350, "第四章两人沿堤走了整整一夜。", w1));
        w1Locations.add(location("雷峰塔", 30.2318, 120.1485, "小说结尾处的远望塔影。", w1));
        w1Locations.add(location("河坊街", 30.2402, 120.1700, "女主角家传茶铺所在的老街。", w1));
        w1Locations.add(location("柳浪闻莺", 30.2416, 120.1567, "第八章午后散步的园子。", w1));
        w1Locations.add(location("中国茶叶博物馆", 30.2265, 120.1180, "书中关于炒茶工艺的段落实地取材于此。", w1));
        w1Locations.add(location("灵隐寺", 30.2408, 120.1020, "番外里一次雨中的上山。", w1));

        List<Location> w2Locations = new ArrayList<>();
        w2Locations.add(location("外白渡桥", 31.2455, 121.4900, "雾夜列车的起点，桥上有全书的第一次相遇。", w2));
        w2Locations.add(location("和平饭店", 31.2390, 121.4900, "爵士乐与密谈发生的大堂。", w2));
        w2Locations.add(location("十六铺码头", 31.2300, 121.5000, "角色别离的码头。", w2));
        w2Locations.add(location("苏州河畔仓库", 31.2470, 121.4700, "旧仓库里藏着列车时刻表。", w2));
        w2Locations.add(location("武康大楼", 31.2050, 121.4380, "女二号的公寓窗台。", w2));
        w2Locations.add(location("田子坊", 31.2080, 121.4690, "弄堂里的小报摊。", w2));
        w2Locations.add(location("老弄堂", 31.2230, 121.4560, "主角童年居住的里弄。", w2));

        List<Location> w3Locations = new ArrayList<>();
        w3Locations.add(location("中山陵", 32.0600, 118.8480, "少年第一次远行的终点。", w3));
        w3Locations.add(location("夫子庙", 32.0200, 118.7880, "元宵灯会的主场景。", w3));
        w3Locations.add(location("总统府", 32.0450, 118.7930, "祖父工作过的地方。", w3));
        w3Locations.add(location("颐和路", 32.0640, 118.7700, "梧桐树下的两排老宅。", w3));
        w3Locations.add(location("玄武湖", 32.0700, 118.7950, "结尾处的一整个夏天。", w3));
        w3Locations.add(location("城南老街", 32.0150, 118.7830, "书中反复出现的小吃摊。", w3));
        w3Locations.add(location("浦口火车站", 32.0900, 118.7300, "离别与重逢的站台。", w3));

        route("西湖夜读线", "从断桥出发沿湖慢走，最后在雷峰塔看灯，适合傍晚起行。",
                w1, 1, 2, admin.getId(), w1Locations.get(0), w1Locations.get(1), w1Locations.get(2), w1Locations.get(3));
        route("旧城茶香线", "走进书中女主角的生活半径：老街、园子、茶博馆与山寺。",
                w1, 1, 2, admin.getId(), w1Locations.get(4), w1Locations.get(5), w1Locations.get(6), w1Locations.get(7));
        route("外滩寻踪线", "沿着黄浦江把《雾都列车》的关键场景串成一条夜行线。",
                w2, 1, 2, admin.getId(), w2Locations.get(0), w2Locations.get(1), w2Locations.get(2), w2Locations.get(3));

        // 用户自建：一条草稿、一条待审核，便于演示"我的路线"与路线审核
        route("我的西湖手账线", "按我自己的脚程把三个喜欢的点位串起来。",
                w1, 2, 0, reader.getId(), w1Locations.get(0), w1Locations.get(2), w1Locations.get(5));
        route("南岸旧梦打卡线", "从夫子庙走到玄武湖，一路都是书里提过的地方。",
                w3, 2, 1, lin.getId(), w3Locations.get(1), w3Locations.get(3), w3Locations.get(4));

        // 打卡记录：让"西湖夜读线"的进度为 2/4，并给作品排行制造差异
        checkin(reader, w1Locations.get(0), "雪没等到，风倒是和书里一样冷。", "checkin-1");
        checkin(reader, w1Locations.get(1), "湖面很静，正好读到第四章。", "checkin-2");
        checkin(lin, w1Locations.get(0), "傍晚来的，断桥上的人比想象中少。", "checkin-3");
        checkin(lin, w1Locations.get(2), "走完苏堤天已经黑了。", null);
        checkin(lin, w2Locations.get(4), "武康大楼的转角果然适合拍照。", "checkin-4");

        // 待审核投稿
        Submission submission = new Submission();
        submission.setUserId(lin.getId());
        submission.setWorkId(w1.getId());
        submission.setName("老城茶馆");
        submission.setLatitude(new BigDecimal("30.2596"));
        submission.setLongitude(new BigDecimal("120.1302"));
        submission.setReason("书中第三章主角与友人在此喝茶长谈，现实中对应西湖边的这间茶馆。");
        submission.setDescription("木质二层小楼，门前有石阶，午后光线很好。");
        submission.setStatus(0);
        submission.setIdempotencyToken(UUID.randomUUID().toString().replace("-", ""));
        submissionMapper.insert(submission);

        SubmissionImage submissionImage = new SubmissionImage();
        submissionImage.setSubmissionId(submission.getId());
        String submissionImageUrl = seedImage("submission-1", "老城茶馆");
        if (submissionImageUrl != null) {
            submissionImage.setUrl(submissionImageUrl);
            submissionImage.setSortOrder(0);
            submissionImageMapper.insert(submissionImage);
        }

        // reader 本人的一条待审投稿，便于个人中心"我的投稿"有数据
        Submission readerSubmission = new Submission();
        readerSubmission.setUserId(reader.getId());
        readerSubmission.setWorkId(w1.getId());
        readerSubmission.setName("孤山放鹤亭");
        readerSubmission.setLatitude(new BigDecimal("30.2530"));
        readerSubmission.setLongitude(new BigDecimal("120.1400"));
        readerSubmission.setReason("书中主人公在孤山脚下避雨，亭子就在放鹤亭附近。");
        readerSubmission.setDescription("石亭临湖，清晨人少。");
        readerSubmission.setStatus(0);
        readerSubmission.setIdempotencyToken(UUID.randomUUID().toString().replace("-", ""));
        submissionMapper.insert(readerSubmission);

        String readerImageUrl = seedImage("submission-2", "孤山放鹤亭");
        if (readerImageUrl != null) {
            SubmissionImage readerImage = new SubmissionImage();
            readerImage.setSubmissionId(readerSubmission.getId());
            readerImage.setUrl(readerImageUrl);
            readerImage.setSortOrder(0);
            submissionImageMapper.insert(readerImage);
        }

        log.info("演示数据初始化完成：作品 {} 个，点位 {} 个，路线 {} 条",
                workMapper.selectCount(null), locationMapper.selectCount(null), routeMapper.selectCount(null));
    }

    private User user(String username, String rawPassword, String email, String role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(rawPassword));
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }

    private Work work(String title, String author, String summary, Long adminId) {
        Work work = new Work();
        work.setTitle(title);
        work.setAuthor(author);
        work.setSummary(summary);
        work.setStatus(1);
        work.setCreatedBy(adminId);
        workMapper.insert(work);
        return work;
    }

    private Location location(String name, double latitude, double longitude, String reason, Work work) {
        Location location = new Location();
        location.setName(name);
        location.setLatitude(BigDecimal.valueOf(latitude));
        location.setLongitude(BigDecimal.valueOf(longitude));
        location.setReason(reason);
        location.setDescription(reason);
        location.setSourceType(2);
        location.setStatus(1);
        location.setCheckinCount(0);
        location.setHotness(0);
        locationMapper.insert(location);

        LocationWork link = new LocationWork();
        link.setLocationId(location.getId());
        link.setWorkId(work.getId());
        link.setIsPrimary(1);
        locationWorkMapper.insert(link);
        return location;
    }

    private Route route(String name, String summary, Work work, int sourceType, int status, Long creatorId,
                        Location... locations) {
        Route route = new Route();
        route.setName(name);
        route.setWorkId(work.getId());
        route.setSummary(summary);
        route.setSourceType(sourceType);
        route.setStatus(status);
        route.setCreatorId(creatorId);
        route.setStopCount(locations.length);
        routeMapper.insert(route);

        int order = 1;
        for (Location location : locations) {
            RouteStop stop = new RouteStop();
            stop.setRouteId(route.getId());
            stop.setLocationId(location.getId());
            stop.setStopOrder(order++);
            routeStopMapper.insert(stop);
        }
        return route;
    }

    private void checkin(User user, Location location, String content, String imageName) {
        Checkin checkin = new Checkin();
        checkin.setUserId(user.getId());
        checkin.setLocationId(location.getId());
        checkin.setContent(content);
        checkin.setStatus(1);
        checkin.setCheckinTime(LocalDateTime.now().minusDays(3 - (checkinMapper.selectCount(null) % 4)));
        checkinMapper.insert(checkin);

        if (imageName != null) {
            String url = seedImage(imageName, location.getName());
            if (url != null) {
                CheckinImage image = new CheckinImage();
                image.setCheckinId(checkin.getId());
                image.setUrl(url);
                image.setSortOrder(0);
                checkinImageMapper.insert(image);
            }
        }

        location.setCheckinCount((location.getCheckinCount() == null ? 0 : location.getCheckinCount()) + 1);
        location.setHotness((location.getHotness() == null ? 0 : location.getHotness()) + 1);
        locationMapper.updateById(location);
    }

    /**
     * 生成演示用示意图（SVG 文本），避免演示环境出现图片裂图
     */
    private String seedImage(String fileName, String text) {
        try {
            Path dir = Paths.get(uploadDir, "demo").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String svg = """
                    <svg xmlns="http://www.w3.org/2000/svg" width="400" height="300">
                      <defs>
                        <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
                          <stop offset="0%%" stop-color="#5b7a6b"/>
                          <stop offset="100%%" stop-color="#2f4858"/>
                        </linearGradient>
                      </defs>
                      <rect width="400" height="300" fill="url(#g)"/>
                      <text x="24" y="160" font-size="26" fill="#f4efe6" font-family="sans-serif">%s</text>
                      <text x="24" y="200" font-size="14" fill="#d8d2c4" font-family="sans-serif">ScriptWander 演示图片</text>
                    </svg>
                    """.formatted(text);
            Files.writeString(dir.resolve(fileName + ".svg"), svg);
            return "/uploads/demo/" + fileName + ".svg";
        } catch (Exception e) {
            log.warn("演示图片生成失败：{}", e.getMessage());
            return null;
        }
    }
}
