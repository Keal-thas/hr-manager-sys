package com.hrmanager.notice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.EnableStatus;
import com.hrmanager.notice.dto.TemplateSaveRequest;
import com.hrmanager.notice.entity.NoticeTemplate;
import com.hrmanager.notice.mapper.NoticeTemplateMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/** 通知模板. */
@Service
@RequiredArgsConstructor
public class NoticeTemplateService {

    private final NoticeTemplateMapper templateMapper;

    public List<NoticeTemplate> list(String status, String keyword) {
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
    public NoticeTemplate create(TemplateSaveRequest body) {
        if (!StringUtils.hasText(body.getTitle()) || !StringUtils.hasText(body.getContent())) {
            throw new BusinessException("模板标题和内容不能为空");
        }
        NoticeText.checkLength("模板", body.getTitle(), body.getContent());
        return save(body.getTitle(), body.getContent());
    }

    /** 空值保持原值. */
    @Transactional
    public NoticeTemplate update(Long id, TemplateSaveRequest body) {
        NoticeTemplate template = get(id);
        NoticeText.checkLength("模板", body.getTitle(), body.getContent());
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
    public void setStatus(Long id, EnableStatus status) {
        NoticeTemplate template = get(id);
        template.setStatus(status);
        templateMapper.updateById(template);
    }

    /** 调用方已经校验过标题和内容. */
    NoticeTemplate save(String title, String content) {
        NoticeTemplate template = new NoticeTemplate();
        template.setTitle(title);
        template.setContent(content);
        template.setStatus(EnableStatus.ACTIVE);
        templateMapper.insert(template);
        return template;
    }

    private NoticeTemplate get(Long id) {
        NoticeTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new BusinessException("模板不存在");
        }
        return template;
    }
}
