package com.hrmanager.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.attendance.entity.AttendanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AttendanceRecordMapper extends BaseMapper<AttendanceRecord> {

    @Select("SELECT signature_image FROM attendance_record WHERE id = #{id}")
    String selectSignatureImage(Long id);

    /** 个人历史考勤, 按考勤年月倒序. 不读取签名图片. */
    @Select("SELECT r.id, r.batch_id, r.employee_no, r.user_id, r.name, r.department_name, r.status, "
            + "r.signature_time, r.agree, r.data_json, r.created_at, r.updated_at "
            + "FROM attendance_record r JOIN attendance_batch b ON b.id = r.batch_id "
            + "WHERE r.user_id = #{userId} ORDER BY b.batch_year DESC, b.batch_month DESC")
    Page<AttendanceRecord> selectHistory(Page<AttendanceRecord> page, @Param("userId") Long userId);
}
