package com.hrmanager.notice.service;

import com.hrmanager.notice.dto.TemplateSaveRequest;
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
import com.hrmanager.notice.entity.NoticeTemplate;
import com.hrmanager.notice.mapper.MessageNoticeMapper;
import com.hrmanager.notice.mapper.NoticeTemplateMapper;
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

    /** 通知和模板用同一套长度限制, 模板内容可以直接发布. */
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_CONTENT_LENGTH = 10000;

    private final MessageNoticeMapper noticeMapper;
    private final NoticeTemplateMapper templateMapper;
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
        if (!StringUtils.hasText(title)) {
            throw new BusinessException("通知标题不能为空");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new BusinessException("通知标题不能超过100个字符");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("通知内容不能为空");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException("通知内容不能超过10000个字符");
        }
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
            NoticeTemplate template = new NoticeTemplate();
            template.setTitle(title);
            template.setContent(content);
            template.setStatus(EnableStatus.ACTIVE);
            templateMapper.insert(template);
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

    public List<NoticeTemplate> templates(String status, String keyword) {
        LambdaQueryWrapper<NoticeTemplate> wrapper = Wrappers.<NoticeTemplate>lambdaQuery()
                .orderByDesc(NoticeTemplate::getCreatedAt)
                .orderByDesc(NoticeTemplate::getId);
        if (!StringUtils.hasText(status)) {
            wrapper.eq(NoticeTemplate::getStatus, EnableStatus.ACTIVE);
        } else if (!"ALL".equalsIgnoreCase(status)) {
            wrapper.eq(NoticeTemplate::getStatus, status.toUpperCase());
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(NoticeTemplate::getTitle, keyword.trim());
        }
        return templateMapper.selectList(wrapper);
    }

    @Transactional
    public NoticeTemplate createTemplate(TemplateSaveRequest body) {
        if (!StringUtils.hasText(body.getTitle()) || !StringUtils.hasText(body.getContent())) {
            throw new BusinessException("模板标题和内容不能为空");
        }
        validateTemplateLength(body);
        NoticeTemplate template = new NoticeTemplate();
        template.setTitle(body.getTitle());
        template.setContent(body.getContent());
        template.setStatus(EnableStatus.ACTIVE);
        templateMapper.insert(template);
        return template;
    }

    @Transactional
    public NoticeTemplate updateTemplate(Long id, TemplateSaveRequest body) {
        NoticeTemplate template = getTemplate(id);
        validateTemplateLength(body);
        if (StringUtils.hasText(body.getTitle())) {
            template.setTitle(body.getTitle());
        }
        if (StringUtils.hasText(body.getContent())) {
            template.setContent(body.getContent());
        }
        templateMapper.updateById(template);
        return template;
    }

    @Transactional
    public void setTemplateStatus(Long id, EnableStatus status) {
        NoticeTemplate template = getTemplate(id);
        template.setStatus(status);
        templateMapper.updateById(template);
    }

    private NoticeTemplate getTemplate(Long id) {
        NoticeTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new BusinessException("模板不存在");
        }
        return template;
    }

    private void validateTemplateLength(TemplateSaveRequest body) {
        if (body.getTitle() != null && body.getTitle().length() > MAX_TITLE_LENGTH) {
            throw new BusinessException("模板标题不能超过100个字符");
        }
        if (body.getContent() != null && body.getContent().length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException("模板内容不能超过10000个字符");
        }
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
