package com.hrmanager.integration.wecom;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 任务队列的 SQL. 时间比较和写入一律用数据库的 NOW(), 多个应用实例的时钟有偏差也不影响判断.
 * 终态和重试的更新都带 status = 'SENDING': 租约过期被别的实例接手后, 原实例的迟到结果不会覆盖新状态.
 */
@Mapper
public interface WeComTaskMapper extends BaseMapper<WeComTask> {

    /** 锁定到期的待发任务. SKIP LOCKED 让多个实例同时认领也拿不到同一条. 必须在事务里调用. */
    @Select("SELECT id FROM wecom_task WHERE status = 'PENDING' AND next_attempt_at <= NOW() "
            + "ORDER BY id LIMIT #{limit} FOR UPDATE SKIP LOCKED")
    List<Long> lockDue(@Param("limit") int limit);

    @Update("<script>UPDATE wecom_task SET status = 'SENDING', "
            + "locked_until = NOW() + INTERVAL #{leaseSeconds} SECOND, updated_at = NOW() "
            + "WHERE id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int markSending(@Param("ids") List<Long> ids, @Param("leaseSeconds") int leaseSeconds);

    /** 实例崩溃或处理超时, 租约到期的任务回到待发. */
    @Update("UPDATE wecom_task SET status = 'PENDING', locked_until = NULL, updated_at = NOW() "
            + "WHERE status = 'SENDING' AND locked_until < NOW()")
    int releaseExpired();

    @Update("UPDATE wecom_task SET status = #{status}, attempts = attempts + 1, locked_until = NULL, "
            + "last_error = #{error}, updated_at = NOW() WHERE id = #{id} AND status = 'SENDING'")
    int finish(@Param("id") Long id, @Param("status") WeComTaskStatus status, @Param("error") String error);

    @Update("UPDATE wecom_task SET status = 'PENDING', attempts = attempts + 1, "
            + "next_attempt_at = NOW() + INTERVAL #{delaySeconds} SECOND, locked_until = NULL, "
            + "last_error = #{error}, updated_at = NOW() WHERE id = #{id} AND status = 'SENDING'")
    int retryLater(@Param("id") Long id, @Param("delaySeconds") int delaySeconds, @Param("error") String error);

    /** 把死信重新放回队列 (重放). */
    @Update("UPDATE wecom_task SET status = 'PENDING', attempts = 0, next_attempt_at = NOW(), "
            + "last_error = NULL, updated_at = NOW() WHERE status = 'DEAD'")
    int reviveDead();

    /** 分批删除, 避免一次删除几十万行造成长事务和主从延迟. 返回本批删除的行数. */
    @Delete("DELETE FROM wecom_task WHERE status IN ('SENT', 'SKIPPED') "
            + "AND updated_at < NOW() - INTERVAL #{days} DAY LIMIT #{batch}")
    int deleteFinished(@Param("days") int days, @Param("batch") int batch);

    @Delete("DELETE FROM wecom_task WHERE status = 'DEAD' AND updated_at < NOW() - INTERVAL #{days} DAY LIMIT #{batch}")
    int deleteDead(@Param("days") int days, @Param("batch") int batch);
}
