package com.hrmanager.notice.service;

import com.hrmanager.notice.entity.MessageType;
import com.hrmanager.notice.entity.NoticeTarget;
import com.hrmanager.common.PublishStatus;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.notice.dto.PublishNoticeRequest;
import com.hrmanager.notice.dto.PublishNoticeResult;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.TransactionTimeouts;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.Req;
import com.hrmanager.dept.service.DepartmentService;
import com.hrmanager.notice.entity.MessageNotice;
import com.hrmanager.notice.mapper.MessageNoticeMapper;
import com.hrmanager.user.entity.SysUser;
import com.hrmanager.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private final MessageNoticeMapper noticeMapper;
    private final NoticeTemplateService templateService;
    private final SysUserMapper userMapper;
    private final DepartmentService departmentService;
    private final MessageService messageService;

    @Transactional(timeout = TransactionTimeouts.BATCH_SECONDS)
    public PublishNoticeResult publish(PublishNoticeRequest body, Long publisherId) {
        String title = Req.trim(body.getTitle());
        String content = Req.trim(body.getContent());
        NoticeTarget targetType = StringUtils.hasText(body.getTargetType())
                ? NoticeTarget.parse(body.getTargetType().trim()) : NoticeTarget.ALL;
        String targetIds = Req.trim(body.getTargetIds());
        NoticeText.check("通知", title, content);
        List<SysUser> users = resolveUsers(targetType, targetIds);
        if (users.isEmpty()) {
            throw new BusinessException("通知目标为空");
        }
        MessageNotice notice = new MessageNotice();
        notice.setTitle(title);
        notice.setContent(content);
        notice.setTargetType(targetType);
        notice.setTargetIds(targetIds);
        notice.setPublisherId(publisherId);
        notice.setStatus(PublishStatus.PUBLISHED);
        noticeMapper.insert(notice);
        for (SysUser user : users) {
            messageService.send(user.getId(), MessageType.NOTICE, title, content, notice.getId());
        }
        if (body.isSaveAsTemplate()) {
            templateService.save(title, content);
        }
        PublishNoticeResult result = new PublishNoticeResult();
        result.setId(notice.getId());
        result.setTargetCount(users.size());
        return result;
    }

    private List<SysUser> resolveUsers(NoticeTarget targetType, String targetIds) {
        LambdaQueryWrapper<SysUser> wrapper = Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getStatus, EnableStatus.ACTIVE);
        if (targetType != NoticeTarget.ALL) {
            List<Long> ids = parseIds(targetIds);
            if (ids.isEmpty()) {
                return Collections.emptyList();
            }
            if (targetType == NoticeTarget.USER) {
                wrapper.in(SysUser::getId, ids);
            } else {
                wrapper.in(SysUser::getDepartmentId, ids.stream()
                        .flatMap(id -> departmentService.descendantIds(id).stream())
                        .collect(Collectors.toList()));
            }
        }
        return userMapper.selectList(wrapper);
    }

    public PageResult<MessageNotice> page(int page, int size) {
        Page<MessageNotice> result = noticeMapper.selectPage(new Page<>(page, size),
                Wrappers.<MessageNotice>lambdaQuery().orderByDesc(MessageNotice::getCreatedAt)
                        .orderByDesc(MessageNotice::getId));
        return new PageResult<>(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public MessageNotice get(Long id) {
        MessageNotice notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw new BusinessException("通知不存在");
        }
        return notice;
    }

    private List<Long> parseIds(String value) {
        if (!StringUtils.hasText(value)) {
            return Collections.emptyList();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(Long::valueOf)
                .collect(Collectors.toList());
    }
}
