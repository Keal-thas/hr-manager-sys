package com.hrmanager.integration.storage;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
@ActiveProfiles("test")
class FileCleanupJobTests {

    @Autowired
    private FileStore store;
    @Autowired
    private FileObjectMapper mapper;
    @Autowired
    private FileCleanupJob job;

    @Test
    void deletesOnlyExpiredFiles() {
        byte[] content = "x".getBytes(StandardCharsets.UTF_8);
        String expired = store.store("signature", ".png", content, "image/png");
        String kept = store.store("signature", ".png", content, "image/png");
        FileObject object = find(expired);
        object.setExpiresAt(LocalDateTime.now().minusDays(1));
        mapper.updateById(object);

        job.cleanup();

        assertNull(store.load(expired));
        assertNotNull(find(expired).getDeletedAt());
        assertNotNull(store.load(kept));
    }

    private FileObject find(String key) {
        return mapper.selectList(null).stream()
                .filter(item -> item.getStorageKey().equals(key))
                .findFirst()
                .orElseThrow(IllegalStateException::new);
    }
}
