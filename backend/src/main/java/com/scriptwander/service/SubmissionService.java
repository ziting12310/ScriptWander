package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.BizException;
import com.scriptwander.common.GeoUtils;
import com.scriptwander.common.LoginUser;
import com.scriptwander.common.PageResult;
import com.scriptwander.dto.SubmissionDtos;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.SubmissionImage;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.SubmissionImageMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.UserMapper;
import com.scriptwander.mapper.WorkMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 书友端投稿：提交（含幂等与重复检测）、我的投稿、详情、撤回、相似点位
 */
@Service
public class SubmissionService {

    /**
     * 相似点位判定阈值：直线距离 100 米
     */
    private static final double SIMILAR_DISTANCE_METERS = 100.0;

    private final SubmissionMapper submissionMapper;
    private final SubmissionImageMapper submissionImageMapper;
    private final LocationMapper locationMapper;
    private final WorkMapper workMapper;
    private final UserMapper userMapper;

    public SubmissionService(SubmissionMapper submissionMapper, SubmissionImageMapper submissionImageMapper,
                             LocationMapper locationMapper, WorkMapper workMapper, UserMapper userMapper) {
        this.submissionMapper = submissionMapper;
        this.submissionImageMapper = submissionImageMapper;
        this.locationMapper = locationMapper;
        this.workMapper = workMapper;
        this.userMapper = userMapper;
    }

    @Transactional
    public Map<String, Object> create(SubmissionDtos.SubmissionReq req, String idempotencyKey, Long userId) {
        if (!StringUtils.hasText(idempotencyKey)) {
            throw BizException.badRequest("缺少幂等键 X-Idempotency-Key");
        }
        Submission existed = submissionMapper.selectOne(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getIdempotencyToken, idempotencyKey).last("LIMIT 1"));
        if (existed != null) {
            // 同一幂等键重复提交，直接返回首次结果，不产生新记录
            return brief(existed);
        }

        Work work = workMapper.selectById(req.workId());
        if (work == null || work.getStatus() == null || work.getStatus() == 0) {
            throw BizException.notFound("作品不存在或已下架");
        }
        if (req.images() == null || req.images().isEmpty()) {
            throw BizException.badRequest("请至少上传 1 张佐证图片");
        }

        List<Map<String, Object>> similar = detectSimilar(req.workId(), req.latitude().doubleValue(),
                req.longitude().doubleValue(), req.name());
        if (!similar.isEmpty()) {
            throw BizException.unprocessable("检测到疑似重复点位", Map.of("similar", similar));
        }

        Submission submission = new Submission();
        submission.setUserId(userId);
        submission.setWorkId(req.workId());
        submission.setName(req.name());
        submission.setLatitude(req.latitude());
        submission.setLongitude(req.longitude());
        submission.setReason(req.reason());
        submission.setDescription(req.description());
        submission.setStatus(0);
        submission.setIdempotencyToken(idempotencyKey);
        submissionMapper.insert(submission);

        saveImages(submission.getId(), req.images());
        return brief(submission);
    }

    public PageResult<Map<String, Object>> mine(Long userId, Integer status, long page, long size) {
        LambdaQueryWrapper<Submission> wrapper = new LambdaQueryWrapper<Submission>()
                .eq(Submission::getUserId, userId);
        if (status != null) {
            wrapper.eq(Submission::getStatus, status);
        }
        wrapper.orderByDesc(Submission::getId);
        Page<Submission> p = submissionMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(this::toSummary).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    public Map<String, Object> detail(Long id, LoginUser current) {
        Submission submission = requireOwnSubmission(id, current);
        Map<String, Object> map = toSummary(submission);
        map.put("latitude", submission.getLatitude());
        map.put("longitude", submission.getLongitude());
        map.put("reason", submission.getReason());
        map.put("description", submission.getDescription());
        map.put("workId", submission.getWorkId());
        map.put("images", imagesOf(submission.getId()));
        map.put("reviewerName", submission.getReviewerId() == null ? null : usernameOf(submission.getReviewerId()));
        map.put("reviewedAt", submission.getReviewedAt());
        return map;
    }

    public void withdraw(Long id, LoginUser current) {
        Submission submission = requireOwnSubmission(id, current);
        if (submission.getStatus() == null || submission.getStatus() != 0) {
            throw BizException.conflict("仅待审核的投稿可以撤回");
        }
        submission.setStatus(3);
        submissionMapper.updateById(submission);
    }

    /**
     * 重复投稿检测：距离 ≤ 100m 或名称互相包含
     */
    public List<Map<String, Object>> detectSimilar(Long workId, double latitude, double longitude, String name) {
        List<Location> candidates = locationMapper.selectOnlineByWork(workId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Location location : candidates) {
            double distance = GeoUtils.distanceMeters(latitude, longitude,
                    location.getLatitude().doubleValue(), location.getLongitude().doubleValue());
            boolean nameSimilar = StringUtils.hasText(name)
                    && (location.getName().contains(name) || name.contains(location.getName()));
            if (distance <= SIMILAR_DISTANCE_METERS || nameSimilar) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", location.getId());
                item.put("name", location.getName());
                item.put("distance", Math.round(distance * 10) / 10.0);
                result.add(item);
            }
            if (result.size() >= 5) {
                break;
            }
        }
        return result;
    }

    public List<Map<String, Object>> similarOf(Long id, LoginUser current) {
        Submission submission = requireOwnSubmission(id, current);
        return detectSimilar(submission.getWorkId(), submission.getLatitude().doubleValue(),
                submission.getLongitude().doubleValue(), submission.getName());
    }

    private void saveImages(Long submissionId, List<String> urls) {
        int order = 0;
        for (String url : urls) {
            SubmissionImage image = new SubmissionImage();
            image.setSubmissionId(submissionId);
            image.setUrl(url);
            image.setSortOrder(order++);
            submissionImageMapper.insert(image);
        }
    }

    private List<String> imagesOf(Long submissionId) {
        return submissionImageMapper.selectList(new LambdaQueryWrapper<SubmissionImage>()
                        .eq(SubmissionImage::getSubmissionId, submissionId)
                        .orderByAsc(SubmissionImage::getSortOrder))
                .stream().map(SubmissionImage::getUrl).toList();
    }

    private Submission requireOwnSubmission(Long id, LoginUser current) {
        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw BizException.notFound("投稿不存在");
        }
        boolean owner = current != null && current.id().equals(submission.getUserId());
        if (!owner && (current == null || !current.isAdmin())) {
            throw BizException.forbidden("只能查看自己的投稿");
        }
        return submission;
    }

    private String usernameOf(Long userId) {
        User user = userMapper.selectById(userId);
        return user == null ? "已注销用户" : user.getUsername();
    }

    private Map<String, Object> brief(Submission submission) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", submission.getId());
        map.put("status", submission.getStatus());
        map.put("createdAt", submission.getCreatedAt() == null ? LocalDateTime.now() : submission.getCreatedAt());
        return map;
    }

    private Map<String, Object> toSummary(Submission submission) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", submission.getId());
        map.put("name", submission.getName());
        Work work = workMapper.selectById(submission.getWorkId());
        map.put("workTitle", work == null ? "未知作品" : work.getTitle());
        map.put("status", submission.getStatus());
        map.put("reviewComment", submission.getReviewComment());
        map.put("createdAt", submission.getCreatedAt());
        return map;
    }
}
