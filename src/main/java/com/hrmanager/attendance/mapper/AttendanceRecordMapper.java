package com.hrmanager.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.attendance.dto.StatusCount;
import com.hrmanager.attendance.entity.AttendanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AttendanceRecordMapper extends BaseMapper<AttendanceRecord> {

    /** 各批次按状态的人数, batchIds 不能为空. */
    @Select("<script>SELECT batch_id, status, COUNT(*) AS total FROM attendance_record WHERE batch_id IN "
            + "<foreach collection='batchIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "GROUP BY batch_id, status</script>")
    List<StatusCount> countByStatus(@Param("batchIds") List<Long> batchIds);

    /** 个人历史考勤, 按考勤年月倒序. */
    @Select("SELECT r.id, r.batch_id, r.employee_no, r.user_id, r.name, r.department_name, r.status, "
            + "r.signature_time, r.agree, r.data_json, r.created_at, r.updated_at "
            + "FROM attendance_record r JOIN attendance_batch b ON b.id = r.batch_id "
            + "WHERE r.user_id = #{userId} ORDER BY b.batch_year DESC, b.batch_month DESC")
    Page<AttendanceRecord> selectHistory(Page<AttendanceRecord> page, @Param("userId") Long userId);
}
