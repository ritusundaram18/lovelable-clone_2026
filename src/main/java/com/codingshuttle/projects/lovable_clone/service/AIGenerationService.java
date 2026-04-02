package com.codingshuttle.projects.lovable_clone.service;

import com.codingshuttle.projects.lovable_clone.mapper.ProjectMemberMapper;
import reactor.core.publisher.Flux;

public interface AIGenerationService {
    Flux<String> streamResponse(String message, Long aLong);


}
