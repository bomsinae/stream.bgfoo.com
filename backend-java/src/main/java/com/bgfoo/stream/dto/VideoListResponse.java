package com.bgfoo.stream.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class VideoListResponse {
    private List<Video> result;
    private boolean success;
    private List<Object> errors;
    private List<Object> messages;

    @Data
    public static class Video {
        private String uid;
        private String preview;
        private String thumbnail;
        
        @JsonProperty("readyToStream")
        private Boolean readyToStream;
        
        private Status status;
        private Map<String, Object> meta;
        private String created;
        private Long size;
        private String duration;
        
        @Data
        public static class Status {
            private String state;
            
            @JsonProperty("pctComplete")
            private String pctComplete;
        }
    }
}
