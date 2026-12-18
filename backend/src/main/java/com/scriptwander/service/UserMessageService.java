package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.UserMessage;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.UserMessageMapper;
import com.scriptwander.vo.CheckinUserVO;
import com.scriptwander.vo.UserMessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 书友主页留言板（C 档）
 * <p>规则：登录后可留言，不能给自己留言；删除权限只有两种——留言作者本人，或留言板主人。
 * 留言不支持编辑，避免出现"改口"后的追责歧义。</p>
 */
@Service
@RequiredArgsConstructor
public class UserMessageService {

    private static final int STATUS_NORMAL = 1;

    private static final int USER_NORMAL = 1;

    private final UserMessageMapper userMessageMapper;

    private final AppUserMapper appUserMapper;

    /**
     * 某位书友的留言列表（公开，时间倒序）
     */
    public PageResult<UserMessageVO> pageOf(Long targetUserId, Long viewerId, PageQuery query) {
        Page<UserMessage> page = userMessageMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<UserMessage>()
                        .eq(UserMessage::getTargetUserId, targetUserId)
                        .eq(UserMessage::getStatus, STATUS_NORMAL)
                        .orderByDesc(UserMessage::getCreatedAt)
                        .orderByDesc(UserMessage::getId));
        List<UserMessage> records = page.getRecords();
        Map<Long, AppUser> authors = records.isEmpty()
                ? Map.of()
                : appUserMapper.selectBatchIds(records.stream().map(UserMessage::getAuthorId).distinct().toList())
                        .stream().collect(Collectors.toMap(AppUser::getId, Function.identity()));
        List<UserMessageVO> list = records.stream().map(message -> {
            UserMessageVO vo = new UserMessageVO();
            vo.setId(message.getId());
            vo.setContent(message.getContent());
            vo.setCreatedAt(message.getCreatedAt());
            AppUser author = authors.get(message.getAuthorId());
            if (author != null) {
                vo.setAuthor(new CheckinUserVO(author.getId(), author.getUsername(), author.getAvatarUrl()));
            }
            vo.setCanDelete(viewerId != null
                    && (viewerId.equals(message.getAuthorId()) || viewerId.equals(message.getTargetUserId())));
            return vo;
        }).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 留言总数（公开资料卡展示）
     */
    public long countOf(Long targetUserId) {
        return userMessageMapper.selectCount(new LambdaQueryWrapper<UserMessage>()
                .eq(UserMessage::getTargetUserId, targetUserId)
                .eq(UserMessage::getStatus, STATUS_NORMAL));
    }

    /**
     * 发表留言：不能给自己留言；被留言人须为正常账号
     */
    @Transactional
    public Long create(Long targetUserId, Long authorId, String content) {
        requireNormalUser(targetUserId);
        if (targetUserId.equals(authorId)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "不能给自己留言");
        }
        UserMessage message = new UserMessage();
        message.setTargetUserId(targetUserId);
        message.setAuthorId(authorId);
        message.setContent(content.trim());
        message.setStatus(STATUS_NORMAL);
        message.setCreatedAt(LocalDateTime.now());
        userMessageMapper.insert(message);
        return message.getId();
    }

    /**
     * 删除留言：留言作者本人或留言板主人
     */
    @Transactional
    public void delete(Long targetUserId, Long messageId, Long operatorId) {
        UserMessage message = userMessageMapper.selectById(messageId);
        if (message == null || !targetUserId.equals(message.getTargetUserId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "留言不存在");
        }
        boolean allowed = operatorId.equals(message.getAuthorId())
                || operatorId.equals(message.getTargetUserId());
        if (!allowed) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权删除该留言");
        }
        userMessageMapper.deleteById(messageId);
    }

    private void requireNormalUser(Long userId) {
        AppUser user = userId == null ? null : appUserMapper.selectById(userId);
        if (user == null || !Integer.valueOf(USER_NORMAL).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "该用户不存在或已停用");
        }
    }
}
