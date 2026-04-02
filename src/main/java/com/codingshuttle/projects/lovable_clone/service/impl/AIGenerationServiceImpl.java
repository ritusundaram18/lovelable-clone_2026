package com.codingshuttle.projects.lovable_clone.service.impl;

import com.codingshuttle.projects.lovable_clone.llm.PromptUtils;
import com.codingshuttle.projects.lovable_clone.security.AuthUtil;
import com.codingshuttle.projects.lovable_clone.service.AIGenerationService;
import com.codingshuttle.projects.lovable_clone.service.ProjectFileService;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Service
@RequiredArgsConstructor
@Slf4j
public class AIGenerationServiceImpl implements AIGenerationService {

    private final ChatClient chatClient;
    private final AuthUtil authUtil;
    private final ProjectFileService projectFileService;
    private static final Pattern FILE_TAG_PATTERN = Pattern.compile("<file path=\"([^\"]+)\">(.*?)</file>", Pattern.DOTALL);



    @Override
    @PreAuthorize("@security.canEditProject(#projectId")
    public Flux<String> streamResponse(String userMessage, Long projectId) {
        Long userId=authUtil.getCurrentUserId();

        createChatSessionIfNotExists(projectId,userId);

        Map<String,Object> advisorParams=Map.of(
                "userId",userId,"projectId",projectId
        );

        StringBuilder fulllResponseBuffer=new StringBuilder();


        return chatClient.prompt()
                .system(PromptUtils.CODE_GENERATION_SYSTEM_PROMPT)
                .user(userMessage)
                .advisors(advisorSpec -> {advisorSpec.params(advisorParams);
                }
                )
                .stream().chatResponse()
                .doOnNext(response ->{
                    String content=response.getResult().getOutput().getText();
                    fulllResponseBuffer.append(content);

                })
                .doOnComplete(() -> {
                    Schedulers.boundedElastic().schedule(() -> {
                        parseAndSaveFiles(fulllResponseBuffer.toString(), projectId);

                    });
                })
                .doOnError(error -> log.error("Error during streaming for projectId {}",projectId))
                .map(response -> Objects.requireNonNull(response.getResult().getOutput().getText()));
    }

    private void parseAndSaveFiles(String fullResponse, Long projectId) {
        String dummy = """
                <<messgae> </message>""";

        Matcher matcher = FILE_TAG_PATTERN.matcher(fullResponse);
        while (matcher.find()) {
            String filePath = matcher.group(1);
            String fileContent = matcher.group(2).trim();
            projectFileService.saveFile(projectId, filePath, fileContent);


        }
    }

    private void createChatSessionIfNotExists(Long projectId, Long userId) {
    }
}
