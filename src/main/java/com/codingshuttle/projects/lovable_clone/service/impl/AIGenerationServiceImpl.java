package com.codingshuttle.projects.lovable_clone.service.impl;

import com.codingshuttle.projects.lovable_clone.entity.*;
import com.codingshuttle.projects.lovable_clone.enums.ChatEventType;
import com.codingshuttle.projects.lovable_clone.enums.MessageRole;
import com.codingshuttle.projects.lovable_clone.error.ResourceNotFoundException;
import com.codingshuttle.projects.lovable_clone.llm.LlmResponseParser;
import com.codingshuttle.projects.lovable_clone.llm.PromptUtils;
import com.codingshuttle.projects.lovable_clone.llm.advisors.FileTreeContextAdvisors;
import com.codingshuttle.projects.lovable_clone.llm.tools.CodeGenerationTools;
import com.codingshuttle.projects.lovable_clone.repository.*;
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

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Service
@RequiredArgsConstructor
@Slf4j
public class AIGenerationServiceImpl implements AIGenerationService {

    private final ChatClient chatClient;
    private final AuthUtil authUtil;
    private final ProjectFileService projectFileService;
    private final FileTreeContextAdvisors fileTreeContextAdvisor;
    private  final LlmResponseParser llmResponseParser;
    private  final ProjectRepository projectRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final UserRepository userRepository;
    private  final ChatMessageRepository chatMessageRepository;
    private final ChatEvent chatEvent;
    private final ChatEventRepository chatEventRepository;
    private static final Pattern FILE_TAG_PATTERN = Pattern.compile("<file path=\"([^\"]+)\">(.*?)</file>", Pattern.DOTALL);



    @Override
    @PreAuthorize("@security.canEditProject(#projectId)")
    public Flux<String> streamResponse(String userMessage, Long projectId) {
        Long userId=authUtil.getCurrentUserId();

        ChatSession chatSession=createChatSessionIfNotExists(projectId,userId);

        Map<String,Object> advisorParams=Map.of(
                "userId",userId,"projectId",projectId
        );

        StringBuilder fulllResponseBuffer=new StringBuilder();

        CodeGenerationTools codeGenerationTools=new CodeGenerationTools(projectFileService,projectId);

        AtomicReference<Long>startTime=new AtomicReference<>(System.currentTimeMillis());
        AtomicReference<Long>endTime=new AtomicReference<>(0L);

        return chatClient.prompt()
                .system(PromptUtils.CODE_GENERATION_SYSTEM_PROMPT+"--file_tree--"+projectFileService.getFileTree(projectId).toString())
                .user(userMessage)
                .tools(codeGenerationTools)
                .advisors(advisorSpec -> {advisorSpec.params(advisorParams);
                            advisorSpec.advisors(fileTreeContextAdvisor);
                }
                )
                .stream()
                .chatResponse()
                .doOnNext(response ->{
                    String content=response.getResult().getOutput().getText();
                    if(content!=null && !content.isEmpty() && endTime.get()==0){ //first non-empty chunk received
                        endTime.set(System.currentTimeMillis());
                    }

                    fulllResponseBuffer.append(content);

                })
                .doOnComplete(() -> {
                    Schedulers.boundedElastic().schedule(() -> {
//                        parseAndSaveFiles(fulllResponseBuffer.toString(), projectId);
                        long duration=(endTime.get()-startTime.get())/1000;
                        finalizeChats(userMessage,chatSession,fulllResponseBuffer.toString(),projectId);

                    });
                })
                .doOnError(error -> log.error("Error during streaming for projectId {}",projectId))
//                .map(response -> Objects.requireNonNull(response.getResult().getOutput().getText()));
                .handle((resp, sink) -> {
                    var result = resp != null ? resp.getResult() : null;
                    var output = result != null ? result.getOutput() : null;
                    var text   = output != null ? output.getText() : null;

                    if (text != null && !text.isEmpty()) {
                        sink.next(text);
                    }
                    // else: ignore non-text events
                });
    }

    private  void finalizeChats(String userMessage, ChatSession chatSession,String fullText,Long duration){
        Long projectId=chatSession.getProject().getId();
        //save the user message
        chatMessageRepository.save(
                ChatMessage.builder()
                        .chatSession(chatSession)
                        .role(MessageRole.USER)
                        .content(userMessage)

                        .build()
        );
        ChatMessage assistantMessage=
                ChatMessage.builder()
                        .chatSession(chatSession)
                        .role(MessageRole.ASSISTANT)
                        .content(fullText)
                        .build();
        List<ChatEvent> chateventList=llmResponseParser.parseChatEvents(fullText,assistantMessage);
        chateventList.addFirst(ChatEvent.builder()
                        .type(ChatEventType.TOUGHT)
                                .chatMessage(assistantMessage).content("Thouht for"+duration+"s").sequenceOrder(0).
                build());

        chateventList.stream().filter(e->e.getType()== ChatEventType.FILE_EDIT).forEach(e-> projectFileService.saveFile(projectId,e.getFilePath(),e.getContent() == null ? "":e.getContent()));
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

    private ChatSession createChatSessionIfNotExists(Long projectId, Long userId) {
        ChatSessionId chatsessionid=new ChatSessionId(projectId,userId);
        ChatSession chatSession=chatSessionRepository.findById(chatsessionid).orElse(null);
        if(chatSession ==null) {
            Project project=projectRepository.findById(projectId)
                    .orElseThrow(()->new ResourceNotFoundException("project",projectId.toString()));

            User user=userRepository.findById(userId).orElseThrow(()->new ResourceNotFoundException("user",userId.toString()));

            chatSession=ChatSession.builder()
                    .id(chatsessionid)
                    .project(project)
                    .user(user)
                    .build();

            chatSession=chatSessionRepository.save(chatSession);
        }
     return chatSession;
}
}
