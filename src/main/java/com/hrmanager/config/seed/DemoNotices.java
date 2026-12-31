package com.hrmanager.config.seed;

import com.hrmanager.common.EnableStatus;
import com.hrmanager.common.PublishStatus;
import com.hrmanager.notice.entity.MessageNotice;
import com.hrmanager.notice.entity.MessageType;
import com.hrmanager.notice.entity.NoticeTarget;
import com.hrmanager.notice.entity.NoticeTemplate;
import com.hrmanager.notice.mapper.MessageNoticeMapper;
import com.hrmanager.notice.mapper.NoticeTemplateMapper;
import com.hrmanager.user.entity.SysUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 生成演示通知, 通知模板和站内消息. */
@Component
@RequiredArgsConstructor
public class DemoNotices {

    private static final String[][] NOTICES = {
            {"节假日放假安排通知", "请各部门提前做好工作交接和值班安排。"},
            {"考勤签收提醒", "请在考勤发布后三个工作日内完成签收。"},
            {"消防安全演练通知", "本周五下午组织消防演练, 请按指定路线疏散。"},
            {"年度体检安排", "请按部门批次前往指定地点体检。"},
            {"信息安全培训通知", "全体员工需在月底前完成线上培训。"},
            {"高温作业防护提醒", "高温时段注意补水和轮换休息。"},
            {"食堂营业时间调整", "自下周起晚餐供应时间延长半小时。"},
            {"班车线路变更通知", "部分班车站点有调整, 请留意最新线路。"},
            {"年度评优通知", "请各部门于月底前提交年度优秀员工推荐名单。"},
            {"系统维护通知", "本周日晚间进行系统维护, 期间暂停使用。"},
            {"员工满意度调查", "请在本周内完成年度员工满意度问卷。"},
            {"安全生产月活动", "本月开展安全生产培训和应急演练。"}
    };

    private final MessageNoticeMapper noticeMapper;
    private final NoticeTemplateMapper templateMapper;
    private final DemoMessageWriter messageWriter;

    void createNotices(List<SysUser> users, Long publisherId, DemoRandom random) {
        for (int i = 0; i < NOTICES.length; i++) {
            LocalDateTime createdAt = LocalDateTime.now().minusDays((NOTICES.length - i) * 18L);
            MessageNotice notice = new MessageNotice();
            notice.setTitle(NOTICES[i][0]);
            notice.setContent(NOTICES[i][1]);
            notice.setTargetType(NoticeTarget.ALL);
            notice.setPublisherId(publisherId);
            notice.setStatus(PublishStatus.PUBLISHED);
            notice.setCreatedAt(createdAt);
            noticeMapper.insert(notice);
            for (SysUser user : users) {
                messageWriter.write(user.getId(), MessageType.NOTICE, notice.getTitle(), notice.getContent(),
                        notice.getId(), random.chance(70), createdAt);
            }
            NoticeTemplate template = new NoticeTemplate();
            template.setTitle(NOTICES[i][0] + "模板");
            template.setContent(NOTICES[i][1]);
            template.setStatus(i % 4 == 3 ? EnableStatus.DISABLED : EnableStatus.ACTIVE);
            template.setCreatedAt(createdAt);
            templateMapper.insert(template);
        }
        createTargetedNotices(users, publisherId, random);
    }

    /** 增加部门通知和个人通知, 让通知目标类型和收件人范围也有覆盖. */
    private void createTargetedNotices(List<SysUser> users, Long publisherId, DemoRandom random) {
        if (users.isEmpty()) {
            return;
        }
        SysUser single = users.get(users.size() - 1);
        createNotice("个人通知: 信息补充", "请及时更新个人联系方式。", NoticeTarget.USER,
                String.valueOf(single.getId()), Arrays.asList(single), publisherId,
                LocalDateTime.now().minusDays(3), random);
        Map<Long, List<SysUser>> byDepartment = users.stream()
                .filter(user -> user.getDepartmentId() != null)
                .collect(Collectors.groupingBy(SysUser::getDepartmentId));
        Map.Entry<Long, List<SysUser>> department = byDepartment.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .findFirst()
                .orElse(null);
        if (department != null) {
            createNotice("部门通知: 考勤核对", "请本部门员工在本周内完成考勤核对。", NoticeTarget.DEPT,
                    String.valueOf(department.getKey()), department.getValue(), publisherId,
                    LocalDateTime.now().minusDays(5), random);
        }
    }

    private void createNotice(String title, String content, NoticeTarget targetType, String targetIds,
                              List<SysUser> recipients, Long publisherId, LocalDateTime createdAt, DemoRandom random) {
        MessageNotice notice = new MessageNotice();
        notice.setTitle(title);
        notice.setContent(content);
        notice.setTargetType(targetType);
        notice.setTargetIds(targetIds);
        notice.setPublisherId(publisherId);
        notice.setStatus(PublishStatus.PUBLISHED);
        notice.setCreatedAt(createdAt);
        noticeMapper.insert(notice);
        for (SysUser user : recipients) {
            messageWriter.write(user.getId(), MessageType.NOTICE, title, content, notice.getId(),
                    random.chance(50), createdAt);
        }
    }
}
