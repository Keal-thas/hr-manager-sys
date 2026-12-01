package com.hrmanager.integration.transfer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class StoredFile {

    private final String fileName;
    private final byte[] content;
}
