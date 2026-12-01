package com.hrmanager.integration.storage;

/**
 * 文件原件存储. 业务代码只依赖本接口, 键是唯一需要入库的信息.
 */
public interface FileStorage {

    void put(String key, byte[] content, String contentType);

    byte[] get(String key);
}
