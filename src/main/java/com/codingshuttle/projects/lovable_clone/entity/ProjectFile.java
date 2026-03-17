package com.codingshuttle.projects.lovable_clone.entity;

import jakarta.persistence.Entity;

import java.time.Instant;
//@Entity
public class ProjectFile {
    Long id;

    Project project;
    String path;
    String minIOObjectKey;
    Instant createdAt;
    Instant updatedAt;
    User createdBy;
    User updatedBy;
}
