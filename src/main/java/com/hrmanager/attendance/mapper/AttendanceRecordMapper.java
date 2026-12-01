package com.hrmanager.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.attendance.entity.AttendanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AttendanceRecordMapper extends BaseMapper<AttendanceRecord> {

    /** 以下三个方法只供旧签名迁移使用. */
    @Select("SELECT id FROM attendance_record WHERE id > #{afterId} AND signature_key IS NULL "
            + "AND signature_image IS NOT NULL AND signature_image <> '' ORDER BY id LIMIT #{limit}")
    List<Long> selectLegacySignatureIds(@Param("afterId") long afterId, @Param("limit") int limit);

    @Select("SELECT signature_image FROM attendance_record WHERE id = #{id}")
    String selectLegacySignature(Long id);

    @Update("UPDATE attendance_record SET signature_key = #{key} WHERE id = #{id}")
    int updateSignatureKey(@Param("id") Long id, @Param("key") String key);

    /** 个人历史考勤, 按考勤年月倒序. */
    @Select("SELECT r.id, r.batch_id, r.employee_no, r.user_id, r.name, r.department_name, r.status, "
            + "r.signature_time, r.agree, r.data_json, r.created_at, r.updated_at "
            + "FROM attendance_record r JOIN attendance_batch b ON b.id = r.batch_id "
            + "WHERE r.user_id = #{userId} ORDER BY b.batch_year DESC, b.batch_month DESC")
    Page<AttendanceRecord> selectHistory(Page<AttendanceRecord> page, @Param("userId") Long userId);
}
