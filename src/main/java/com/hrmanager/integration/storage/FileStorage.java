package com.hrmanager.integration.storage;

/**
 * 文件原件存储. 业务代码只依赖本接口, 键是唯一需要入库的信息.
 */
public interface FileStorage {

    void put(String key, byte[] content, String contentType);

    /** 对象不存在时返回 null. */
    byte[] get(String key);

    /** 删除对象, 对象本来就不存在也算成功. */
    void delete(String key);
}
