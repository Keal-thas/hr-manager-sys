package com.hrmanager.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hrmanager.attendance.entity.AttendanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AttendanceRecordMapper extends BaseMapper<AttendanceRecord> {

    @Select("SELECT signature_image FROM attendance_record WHERE id = #{id}")
    String selectSignatureImage(Long id);
}
