package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.BizException;
import com.scriptwander.common.PageResult;
import com.scriptwander.dto.ReviewDtos;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.SubmissionImage;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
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
 * 管理端投稿审核：待审队列、详情、通过（生成点位）、拒绝、批量审核
 */
@Service
public class ReviewService {

    private final SubmissionMapper submissionMapper;
    private final SubmissionImageMapper submissionImageMapper;
    private final LocationMapper locationMapper;
    private final LocationWorkMapper locationWorkMapper;
    private final WorkMapper workMapper;
    private final UserMapper userMapper;
    private final SubmissionService submissionService;

    public ReviewService(SubmissionMapper submissionMapper, SubmissionImageMapper submissionImageMapper,
                         LocationMapper locationMapper, LocationWorkMapper locationWorkMapper,
                         WorkMapper workMapper, UserMapper userMapper, SubmissionService submissionService) {
        this.submissionMapper = submissionMapper;
        this.submissionImageMapper = submissionImageMapper;
        this.locationMapper = locationMapper;
        this.locationWorkMapper = locationWorkMapper;
        this.workMapper = workMapper;
        this.userMapper = userMapper;
        this.submissionService = submissionService;
    }

    public PageResult<Map<String, Object>> page(Integer status, Long workId, String keyword, long page, long size) {
        LambdaQueryWrapper<Submission> wrapper = new LambdaQueryWrapper<Submission>()
                .eq(Submission::getStatus, status == null ? 0 : status);
        if (workId != null) {
            wrapper.eq(Submission::getWorkId, workId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Submission::getName, keyword).or().like(Submission::getReason, keyword));
        }
        wrapper.orderByDesc(Submission::getCreatedAt).orderByDesc(Submission::getId);
        Page<Submission> p = submissionMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(this::toRow).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    public Map<String, Object> detail(Long id) {
        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw BizException.notFound("投稿不存在");
        }
        Map<String, Object> map = toRow(submission);
        map.put("latitude", submission.getLatitude());
        map.put("longitude", submission.getLongitude());
        map.put("reason", submission.getReason());
        map.put("description", submission.getDescription());
        map.put("images", submissionImageMapper.selectList(new LambdaQueryWrapper<SubmissionImage>()
                        .eq(SubmissionImage::getSubmissionId, id)
                        .orderByAsc(SubmissionImage::getSortOrder))
                .stream().map(SubmissionImage::getUrl).toList());
        map.put("reviewComment", submission.getReviewComment());
        map.put("reviewedAt", submission.getReviewedAt());
        map.put("similar", submissionService.detectSimilar(submission.getWorkId(),
                submission.getLatitude().doubleValue(), submission.getLongitude().doubleValue(), submission.getName()));
        return map;
    }

    /**
     * 审核通过：更新投稿状态并生成上线点位（同一事务）
     */
    @Transactional
    public Long approve(Long id, String comment, Long reviewerId) {
        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw BizException.notFound("投稿不存在");
        }
        if (submission.getStatus() == null || submission.getStatus() != 0) {
            throw BizException.conflict("该投稿已处理，不能重复审核");
        }
        finishSubmission(submission, 1, comment, reviewerId);

        Location location = new Location();
        location.setName(submission.getName());
        location.setLatitude(submission.getLatitude());
        location.setLongitude(submission.getLongitude());
        location.setReason(submission.getReason());
        location.setDescription(submission.getDescription());
        List<String> images = submissionImageMapper.selectList(new LambdaQueryWrapper<SubmissionImage>()
                        .eq(SubmissionImage::getSubmissionId, id)
                        .orderByAsc(SubmissionImage::getSortOrder))
                .stream().map(SubmissionImage::getUrl).toList();
        location.setCoverUrl(images.isEmpty() ? null : images.get(0));
        location.setSourceType(1);
        location.setSubmitterId(submission.getUserId());
        location.setSubmissionId(submission.getId());
        location.setStatus(1);
        location.setCheckinCount(0);
        location.setHotness(0);
        locationMapper.insert(location);

        LocationWork link = new LocationWork();
        link.setLocationId(location.getId());
        link.setWorkId(submission.getWorkId());
        link.setIsPrimary(1);
        locationWorkMapper.insert(link);
        return location.getId();
    }

    @Transactional
    public void reject(Long id, String comment, Long reviewerId) {
        if (!StringUtils.hasText(comment)) {
            throw BizException.badRequest("拒绝时必须填写审核意见");
        }
        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw BizException.notFound("投稿不存在");
        }
        if (submission.getStatus() == null || submission.getStatus() != 0) {
            throw BizException.conflict("该投稿已处理，不能重复审核");
        }
        finishSubmission(submission, 2, comment, reviewerId);
    }

    /**
     * 批量审核：逐条执行，失败的 id 原样回传，便于前端提示
     */
    @Transactional
    public Map<String, Object> batchReview(ReviewDtos.BatchReviewReq req, Long reviewerId) {
        boolean approve = "approve".equalsIgnoreCase(req.action());
        if (!approve && !"reject".equalsIgnoreCase(req.action())) {
            throw BizException.badRequest("审核动作仅支持 approve 或 reject");
        }
        int success = 0;
        List<Long> failIds = new ArrayList<>();
        for (Long id : req.ids()) {
            try {
                if (approve) {
                    approve(id, req.comment(), reviewerId);
                } else {
                    reject(id, req.comment(), reviewerId);
                }
                success++;
            } catch (BizException e) {
                failIds.add(id);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", success);
        result.put("failIds", failIds);
        return result;
    }

    private void finishSubmission(Submission submission, int status, String comment, Long reviewerId) {
        submission.setStatus(status);
        submission.setReviewComment(comment);
        submission.setReviewerId(reviewerId);
        submission.setReviewedAt(LocalDateTime.now());
        submissionMapper.updateById(submission);
    }

    private Map<String, Object> toRow(Submission submission) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", submission.getId());
        map.put("name", submission.getName());
        Work work = workMapper.selectById(submission.getWorkId());
        map.put("workId", submission.getWorkId());
        map.put("workTitle", work == null ? "未知作品" : work.getTitle());
        User user = userMapper.selectById(submission.getUserId());
        map.put("submitterId", submission.getUserId());
        map.put("submitterName", user == null ? "已注销用户" : user.getUsername());
        map.put("status", submission.getStatus());
        map.put("createdAt", submission.getCreatedAt());
        return map;
    }
}
