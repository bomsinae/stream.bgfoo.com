package com.bgfoo.stream.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class TusUploadRequest {
    @JsonProperty("fileSize")
    private Long fileSize;
}
