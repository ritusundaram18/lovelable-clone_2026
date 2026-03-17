package com.codingshuttle.projects.lovable_clone.entity;

import com.codingshuttle.projects.lovable_clone.enums.PreviewStatus;

import java.time.Instant;

public class Preview {
    Long id;
    Project project;
    String namespace;
    String podName;
    String previewUrl;

    PreviewStatus sttatus;
    Instant startedAt;
    Instant terminatedAt;
    Instant createdAt;
}
