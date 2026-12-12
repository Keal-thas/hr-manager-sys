package com.hrmanager.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 统一维护 created_at 和 updated_at, 业务代码不再手写.
 * 实体字段需要加 {@code @TableField(fill = ...)}.
 *
 * <ul>
 *   <li>插入: 字段为空才填当前时间, 所以可以显式指定 (如演示数据的历史时间).</li>
 *   <li>更新: 总是刷新 updated_at. 只对 updateById 和带实体的 update 生效;
 *       用 lambdaUpdate().set(...) 这类不带实体的更新不会触发, 需要自己 set updated_at.</li>
 * </ul>
 */
@Component
public class TimestampMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        setFieldValByName("updatedAt", LocalDateTime.now(), metaObject);
    }
}
