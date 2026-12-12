package com.hrmanager.common;

/**
 * 事务超时 (秒). 普通事务用 spring.transaction.default-timeout (30 秒);
 * 批量导入, 批量发送这类操作按需求允许的最长 180 秒设置.
 */
public final class TransactionTimeouts {

    public static final int BATCH_SECONDS = 180;

    private TransactionTimeouts() {
    }
}
