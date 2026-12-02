package com.hrmanager.integration.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登记文件元数据. 使用独立事务: 对象一旦写入就一定有登记, 不随调用方的业务事务回滚,
 * 这样清理任务总能找到它.
 */
@Service
@RequiredArgsConstructor
public class FileObjectRegistry {

    private final FileObjectMapper mapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void register(FileObject object) {
        mapper.insert(object);
    }
}
