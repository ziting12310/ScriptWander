package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.SubmitRequest;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.SubmissionImage;
import com.scriptwander.entity.Work;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.SubmissionImageMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.util.GeoUtils;
import com.scriptwander.vo.SimilarVO;
import com.scriptwander.vo.SubmissionBriefVO;
import com.scriptwander.vo.SubmissionCreatedVO;
import com.scriptwander.vo.SubmissionDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 投稿业务：提交（幂等 + 疑似重复提示）、我的投稿、详情、撤回、相似点位
 */
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private static final int STATUS_PENDING = 0;

    private static final int STATUS_WITHDRAWN = 3;

    private static final int WORK_ONLINE = 1;

    private static final int LOCATION_ONLINE = 1;

    private static final double SIMILAR_DISTANCE_METERS = 100D;

    private static final int SIMILAR_LIMIT = 5;

    private static final String ROLE_ADMIN = "ADMIN";

    private final SubmissionMapper submissionMapper;

    private final SubmissionImageMapper submissionImageMapper;

    private final WorkMapper workMapper;

    private final LocationMapper locationMapper;

    private final AppUserMapper appUserMapper;

    @Transactional
    public SubmissionCreatedVO create(Long userId, String idempotencyKey, SubmitRequest request) {
        AppUser submitter = appUserMapper.selectById(userId);
        if (submitter == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        // 角色边界：管理员只做审核与官方内容，不参与书友投稿（避免自我审核）
        if (ROLE_ADMIN.equals(submitter.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "管理员不参与投稿，请使用书友账号");
        }
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "缺少 X-Idempotency-Key");
        }
        Submission existed = submissionMapper.selectOne(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getIdempotencyToken, idempotencyKey));
        if (existed != null) {
            if (!userId.equals(existed.getUserId())) {
                throw new BusinessException(ResultCode.STATUS_CONFLICT, "幂等键已被占用");
            }
            throw new BusinessException(ResultCode.IDEMPOTENT_DUPLICATE, "重复提交，已返回首次结果",
                    Map.of("id", existed.getId(), "status", existed.getStatus()));
        }
        Work work = workMapper.selectById(request.getWorkId());
        if (work == null || !Integer.valueOf(WORK_ONLINE).equals(work.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "作品不存在或已下架");
        }
        if (!Boolean.TRUE.equals(request.getConfirmDuplicate())) {
            List<SimilarVO> similar = similar(request.getLatitude(), request.getLongitude(), request.getName());
            if (!similar.isEmpty()) {
                throw new BusinessException(ResultCode.BUSINESS_REJECT, "检测到疑似重复点位",
                        Map.of("similar", similar));
            }
        }
        LocalDateTime now = LocalDateTime.now();
        Submission submission = new Submission();
        submission.setUserId(userId);
        submission.setWorkId(request.getWorkId());
        submission.setName(request.getName().trim());
        submission.setLatitude(request.getLatitude());
        submission.setLongitude(request.getLongitude());
        submission.setReason(request.getReason());
        submission.setDescription(request.getDescription());
        submission.setStatus(STATUS_PENDING);
        submission.setIdempotencyToken(idempotencyKey);
        submission.setCreatedAt(now);
        submission.setUpdatedAt(now);
        submissionMapper.insert(submission);
        List<String> images = request.getImages();
        for (int index = 0; index < images.size(); index++) {
            SubmissionImage image = new SubmissionImage();
            image.setSubmissionId(submission.getId());
            image.setUrl(images.get(index));
            image.setSortOrder(index);
            image.setCreatedAt(now);
            submissionImageMapper.insert(image);
        }
        return new SubmissionCreatedVO(submission.getId(), submission.getStatus(), submission.getCreatedAt());
    }

    public PageResult<SubmissionBriefVO> pageMine(Long userId, Integer status, PageQuery query) {
        Page<Submission> page = submissionMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Submission>()
                        .eq(Submission::getUserId, userId)
                        .eq(status != null, Submission::getStatus, status)
                        .orderByDesc(Submission::getCreatedAt)
                        .orderByDesc(Submission::getId));
        Map<Long, String> workTitles = workTitles(page.getRecords().stream()
                .map(Submission::getWorkId).distinct().toList());
        List<SubmissionBriefVO> list = page.getRecords().stream()
                .map(submission -> SubmissionBriefVO.of(submission, workTitles.get(submission.getWorkId())))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public SubmissionDetailVO getDetail(Long userId, Long id) {
        Submission submission = requireOwned(userId, id);
        List<String> images = submissionImageMapper.selectList(new LambdaQueryWrapper<SubmissionImage>()
                        .eq(SubmissionImage::getSubmissionId, id)
                        .orderByAsc(SubmissionImage::getSortOrder))
                .stream().map(SubmissionImage::getUrl).toList();
        Work work = workMapper.selectById(submission.getWorkId());
        String reviewerName = null;
        if (submission.getReviewerId() != null) {
            AppUser reviewer = appUserMapper.selectById(submission.getReviewerId());
            reviewerName = reviewer == null ? null : reviewer.getUsername();
        }
        return SubmissionDetailVO.of(submission, work == null ? null : work.getTitle(), images, reviewerName);
    }

    @Transactional
    public void withdraw(Long userId, Long id) {
        Submission submission = requireOwned(userId, id);
        if (!Integer.valueOf(STATUS_PENDING).equals(submission.getStatus())) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "仅待审核的投稿可撤回");
        }
        int updated = submissionMapper.update(null, new LambdaUpdateWrapper<Submission>()
                .eq(Submission::getId, id)
                .eq(Submission::getStatus, STATUS_PENDING)
                .set(Submission::getStatus, STATUS_WITHDRAWN)
                .set(Submission::getUpdatedAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "投稿状态已变更，请刷新后重试");
        }
    }

    public List<SimilarVO> similarOfSubmission(Long userId, Long id) {
        Submission submission = requireOwned(userId, id);
        return similar(submission.getLatitude(), submission.getLongitude(), submission.getName());
    }

    /**
     * 坐标 100 米内或名称互相包含视为疑似重复
     */
    public List<SimilarVO> similar(BigDecimal latitude, BigDecimal longitude, String name) {
        List<Location> locations = locationMapper.selectList(new LambdaQueryWrapper<Location>()
                .eq(Location::getStatus, LOCATION_ONLINE));
        List<SimilarVO> result = new ArrayList<>();
        for (Location location : locations) {
            double distance = GeoUtils.distanceMeters(latitude.doubleValue(), longitude.doubleValue(),
                    location.getLatitude().doubleValue(), location.getLongitude().doubleValue());
            if (distance <= SIMILAR_DISTANCE_METERS || nameSimilar(name, location.getName())) {
                result.add(new SimilarVO(location.getId(), location.getName(),
                        Math.round(distance * 10) / 10.0));
            }
        }
        result.sort(Comparator.comparingDouble(SimilarVO::getDistance));
        return result.stream().limit(SIMILAR_LIMIT).toList();
    }

    private Submission requireOwned(Long userId, Long id) {
        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "投稿不存在");
        }
        if (!userId.equals(submission.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看该投稿");
        }
        return submission;
    }

    private boolean nameSimilar(String source, String target) {
        if (!StringUtils.hasText(source) || !StringUtils.hasText(target)) {
            return false;
        }
        String left = source.trim().toLowerCase(Locale.ROOT);
        String right = target.trim().toLowerCase(Locale.ROOT);
        return left.contains(right) || right.contains(left);
    }

    private Map<Long, String> workTitles(List<Long> workIds) {
        if (workIds.isEmpty()) {
            return Map.of();
        }
        return workMapper.selectBatchIds(workIds).stream()
                .collect(Collectors.toMap(Work::getId, Work::getTitle));
    }
}
