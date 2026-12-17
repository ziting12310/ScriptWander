package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.AdminSubmissionQuery;
import com.scriptwander.dto.BatchReviewRequest;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.SubmissionImage;
import com.scriptwander.entity.Work;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.SubmissionImageMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.vo.AdminSubmissionBriefVO;
import com.scriptwander.vo.AdminSubmissionDetailVO;
import com.scriptwander.vo.BatchReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 审核业务：待审队列、审核详情、通过（生成上线点位）、拒绝、批量审核
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final int STATUS_PENDING = 0;

    private static final int STATUS_APPROVED = 1;

    private static final int STATUS_REJECTED = 2;

    private static final int SOURCE_USER_SUBMISSION = 1;

    private static final int LOCATION_ONLINE = 1;

    private static final int PRIMARY_WORK = 1;

    private static final String ACTION_APPROVE = "approve";

    private static final String ACTION_REJECT = "reject";

    private final SubmissionMapper submissionMapper;

    private final SubmissionImageMapper submissionImageMapper;

    private final LocationMapper locationMapper;

    private final LocationWorkMapper locationWorkMapper;

    private final WorkMapper workMapper;

    private final AppUserMapper appUserMapper;

    private final SubmissionService submissionService;

    private final PlatformTransactionManager transactionManager;

    public PageResult<AdminSubmissionBriefVO> page(AdminSubmissionQuery query) {
        int status = query.getStatus() == null ? STATUS_PENDING : query.getStatus();
        Page<Submission> page = submissionMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Submission>()
                        .eq(Submission::getStatus, status)
                        .eq(query.getWorkId() != null, Submission::getWorkId, query.getWorkId())
                        .like(StringUtils.hasText(query.getKeyword()), Submission::getName, query.getKeyword())
                        .orderByDesc(Submission::getCreatedAt)
                        .orderByDesc(Submission::getId));
        List<Submission> records = page.getRecords();
        Map<Long, String> workTitles = workTitles(records.stream().map(Submission::getWorkId).distinct().toList());
        Map<Long, String> submitterNames = userNames(records.stream().map(Submission::getUserId).distinct().toList());
        List<AdminSubmissionBriefVO> list = records.stream()
                .map(submission -> AdminSubmissionBriefVO.of(submission,
                        workTitles.get(submission.getWorkId()), submitterNames.get(submission.getUserId())))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public AdminSubmissionDetailVO detail(Long id) {
        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "投稿不存在");
        }
        AdminSubmissionDetailVO vo = new AdminSubmissionDetailVO();
        vo.setId(submission.getId());
        vo.setWorkId(submission.getWorkId());
        Work work = workMapper.selectById(submission.getWorkId());
        vo.setWorkTitle(work == null ? null : work.getTitle());
        vo.setName(submission.getName());
        vo.setLatitude(submission.getLatitude());
        vo.setLongitude(submission.getLongitude());
        vo.setReason(submission.getReason());
        vo.setDescription(submission.getDescription());
        vo.setStatus(submission.getStatus());
        vo.setReviewComment(submission.getReviewComment());
        vo.setCreatedAt(submission.getCreatedAt());
        vo.setReviewedAt(submission.getReviewedAt());
        vo.setImages(imagesOf(id));
        vo.setSubmitterId(submission.getUserId());
        vo.setSubmitterName(userName(submission.getUserId()));
        vo.setReviewerName(submission.getReviewerId() == null ? null : userName(submission.getReviewerId()));
        vo.setSimilar(submissionService.similar(submission.getLatitude(), submission.getLongitude(),
                submission.getName()));
        return vo;
    }

    @Transactional
    public Long approve(Long reviewerId, Long id, String comment) {
        return approveInternal(reviewerId, id, comment);
    }

    @Transactional
    public void reject(Long reviewerId, Long id, String comment) {
        rejectInternal(reviewerId, id, comment);
    }

    public BatchReviewVO batchReview(Long reviewerId, BatchReviewRequest request) {
        String action = request.getAction();
        if (!ACTION_APPROVE.equals(action) && !ACTION_REJECT.equals(action)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "action 仅支持 approve / reject");
        }
        if (ACTION_REJECT.equals(action) && !StringUtils.hasText(request.getComment())) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "拒绝时请填写审核意见");
        }
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        List<Long> failIds = new ArrayList<>();
        int successCount = 0;
        for (Long id : request.getIds()) {
            try {
                template.executeWithoutResult(status -> {
                    if (ACTION_APPROVE.equals(action)) {
                        approveInternal(reviewerId, id, request.getComment());
                    } else {
                        rejectInternal(reviewerId, id, request.getComment());
                    }
                });
                successCount++;
            } catch (BusinessException e) {
                failIds.add(id);
            }
        }
        return new BatchReviewVO(successCount, failIds);
    }

    /**
     * 通过：更新投稿 + 生成上线点位 + 建立作品关联，同一事务
     */
    private Long approveInternal(Long reviewerId, Long id, String comment) {
        Submission submission = requirePending(id);
        LocalDateTime now = LocalDateTime.now();
        int updated = submissionMapper.update(null, new LambdaUpdateWrapper<Submission>()
                .eq(Submission::getId, id)
                .eq(Submission::getStatus, STATUS_PENDING)
                .set(Submission::getStatus, STATUS_APPROVED)
                .set(Submission::getReviewerId, reviewerId)
                .set(Submission::getReviewedAt, now)
                .set(Submission::getReviewComment, comment)
                .set(Submission::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "投稿状态已变更，请刷新后重试");
        }
        List<String> images = imagesOf(id);
        Location location = new Location();
        location.setName(submission.getName());
        location.setLatitude(submission.getLatitude());
        location.setLongitude(submission.getLongitude());
        location.setReason(submission.getReason());
        location.setDescription(submission.getDescription());
        location.setCoverUrl(images.isEmpty() ? null : images.get(0));
        location.setSourceType(SOURCE_USER_SUBMISSION);
        location.setSubmitterId(submission.getUserId());
        location.setSubmissionId(submission.getId());
        location.setStatus(LOCATION_ONLINE);
        location.setCheckinCount(0);
        location.setHotness(0);
        location.setCreatedAt(now);
        location.setUpdatedAt(now);
        locationMapper.insert(location);
        LocationWork link = new LocationWork();
        link.setLocationId(location.getId());
        link.setWorkId(submission.getWorkId());
        link.setIsPrimary(PRIMARY_WORK);
        link.setCreatedAt(now);
        locationWorkMapper.insert(link);
        return location.getId();
    }

    private void rejectInternal(Long reviewerId, Long id, String comment) {
        if (!StringUtils.hasText(comment)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "请填写审核意见");
        }
        if (comment.length() > 500) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "审核意见不能超过 500 字");
        }
        requirePending(id);
        LocalDateTime now = LocalDateTime.now();
        int updated = submissionMapper.update(null, new LambdaUpdateWrapper<Submission>()
                .eq(Submission::getId, id)
                .eq(Submission::getStatus, STATUS_PENDING)
                .set(Submission::getStatus, STATUS_REJECTED)
                .set(Submission::getReviewerId, reviewerId)
                .set(Submission::getReviewedAt, now)
                .set(Submission::getReviewComment, comment)
                .set(Submission::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "投稿状态已变更，请刷新后重试");
        }
    }

    private Submission requirePending(Long id) {
        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "投稿不存在");
        }
        if (!Integer.valueOf(STATUS_PENDING).equals(submission.getStatus())) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "该投稿已审核或已撤回");
        }
        return submission;
    }

    private List<String> imagesOf(Long submissionId) {
        return submissionImageMapper.selectList(new LambdaQueryWrapper<SubmissionImage>()
                        .eq(SubmissionImage::getSubmissionId, submissionId)
                        .orderByAsc(SubmissionImage::getSortOrder))
                .stream().map(SubmissionImage::getUrl).toList();
    }

    private Map<Long, String> workTitles(List<Long> workIds) {
        if (workIds.isEmpty()) {
            return Map.of();
        }
        return workMapper.selectBatchIds(workIds).stream()
                .collect(Collectors.toMap(Work::getId, Work::getTitle));
    }

    private Map<Long, String> userNames(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return appUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(AppUser::getId, AppUser::getUsername));
    }

    private String userName(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        return user == null ? null : user.getUsername();
    }
}
