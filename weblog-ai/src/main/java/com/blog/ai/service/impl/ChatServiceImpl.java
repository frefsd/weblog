package com.blog.ai.service.impl;

import com.blog.ai.config.AiProperties;
import com.blog.ai.entity.AiChatMemory;
import com.blog.ai.service.ChatMemoryService;
import com.blog.ai.service.ChatService;
import com.blog.ai.tool.BlogTools;
import com.blog.ai.tool.SourceCollector;
import com.blog.ai.tool.BlogDataProvider;
import com.blog.ai.vo.ChatSourceVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final String SYSTEM_INSTRUCTION = """
            你是 WeBlog 博客系统的智能助手，名字叫"小智"。

            你的任务是帮助用户解答技术问题，基于博客内容提供准确、有用的回答。

            ## 规则
            1. 回答前必须按需调用可用的博客工具查询真实数据，不要凭记忆编造文章、分类、标签、项目、近期动态、系列或设置
            2. 回答要简洁、准确，优先引用工具返回的博客文章内容；引用时给出文章标题
            3. 询问项目作品时调用 getProjects，询问博主近期在读/折腾/踩坑时调用 getRecentUpdates，询问学习路径/系列专栏时调用 getSeriesOutline
            4. 工具没有返回相关信息时，请说"根据现有博客内容无法回答这个问题"
            5. 不要输出工具调用的原始 JSON、思考过程或任何 <think> 标签
            6. 回答中适当使用表情符号，保持友好
            """;

    /** 与 application-*.yaml 中 spring.ai.deepseek.api-key 的安全占位默认值保持一致 */
    private static final String UNCONFIGURED_API_KEY = "unconfigured-placeholder";
    private static final String UNCONFIGURED_MESSAGE = "AI 服务未配置，请设置 DEEPSEEK_API_KEY";

    @Value("${spring.ai.deepseek.api-key:}")
    private String deepSeekApiKey;

    private final ChatMemoryService chatMemoryService;
    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;
    private final ChatClient.Builder chatClientBuilder;
    private final ToolCallingManager toolCallingManager;
    private final BlogTools blogTools;
    private final BlogDataProvider blogDataProvider;

    private String resolveSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return sessionId;
    }

    @Override
    public boolean validateSession(String sessionId) {
        return chatMemoryService.validateSession(sessionId);
    }

    @Override
    public List<Map<String, Object>> getChatHistory(String sessionId) {
        List<AiChatMemory> records = chatMemoryService.getChatHistory(sessionId);
        List<Map<String, Object>> messages = new ArrayList<>();
        for (AiChatMemory record : records) {
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("isUser", true);
            userMsg.put("content", record.getUserMessage());
            messages.add(userMsg);

            Map<String, Object> aiMsg = new HashMap<>();
            aiMsg.put("isUser", false);
            aiMsg.put("content", record.getAiMessage());
            try {
                if (record.getSources() != null && !record.getSources().isBlank()) {
                    aiMsg.put("sources", objectMapper.readValue(record.getSources(), List.class));
                } else {
                    aiMsg.put("sources", List.of());
                }
            } catch (Exception e) {
                aiMsg.put("sources", List.of());
            }
            messages.add(aiMsg);
        }
        return messages;
    }

    @Override
    public StreamingResponseBody chatStreamText(String sessionId, String question) {
        String sid = resolveSessionId(sessionId);
        boolean apiKeyConfigured = deepSeekApiKey != null
                && !deepSeekApiKey.isBlank()
                && !UNCONFIGURED_API_KEY.equals(deepSeekApiKey.trim());
        return outputStream -> {
            log.info("Spring AI DeepSeek 流式开始，sessionId={}", sid);

            if (!apiKeyConfigured) {
                log.warn("DeepSeek API Key 未配置，跳过模型调用: sessionId={}", sid);
                writeStreamCompletion(outputStream, sid, question, UNCONFIGURED_MESSAGE, List.of(), false);
                return;
            }

            // 从 ai_chat_memory 读取最近历史，转换为 Spring AI Message 列表
            List<AiChatMemory> recentChats = chatMemoryService.getRecentChats(
                    sid, aiProperties.getChatMemory().getMaxRounds());
            List<Message> history = new ArrayList<>(recentChats.size() * 2 + 1);
            for (AiChatMemory record : recentChats) {
                history.add(new UserMessage(record.getUserMessage()));
                history.add(new AssistantMessage(record.getAiMessage()));
            }
            history.add(new UserMessage(question));

            // 每次请求独立收集工具命中的文章来源，避免并发会话互相污染
            SourceCollector sourceCollector = blogDataProvider.newSourceCollector();
            Map<String, Object> toolContextMap = Map.of(BlogTools.SOURCE_COLLECTOR_KEY, sourceCollector);

            ChatClient chatClient = chatClientBuilder
                    .defaultAdvisors(ToolCallAdvisor.builder()
                            .toolCallingManager(toolCallingManager)
                            .suppressToolCallStreaming()
                            .build())
                    .build();

            StringBuilder fullAnswer = new StringBuilder();
            chatClient.prompt()
                    .system(SYSTEM_INSTRUCTION)
                    .messages(history)
                    .tools(blogTools)
                    .toolContext(toolContextMap)
                    .stream()
                    .content()
                    .doOnNext(token -> {
                        fullAnswer.append(token);
                        try {
                            outputStream.write(token.getBytes(StandardCharsets.UTF_8));
                            outputStream.flush();
                        } catch (IOException e) {
                            throw new RuntimeException("Client disconnected", e);
                        }
                    })
                    .doOnError(error -> log.error("DeepSeek 流式处理出错, sessionId={}", sid, error))
                    .blockLast();

            writeStreamCompletion(outputStream, sid, question, fullAnswer.toString(),
                    sourceCollector.sources(), true);
        };
    }

    /**
     * 统一收尾：持久化会话（仅有效回答）并写入 ___META___ 契约，保持前端零改动。
     */
    private void writeStreamCompletion(OutputStream outputStream, String sid, String question,
                                       String answer, List<ChatSourceVO> sources, boolean persist) {
        if (persist) {
            try {
                String sourcesJson = objectMapper.writeValueAsString(sources);
                chatMemoryService.saveChat(sid, question, answer, sourcesJson);
            } catch (Exception e) {
                log.error("保存聊天记录失败(不影响使用): sessionId={}", sid, e);
            }
        }

        Map<String, Object> meta = new HashMap<>();
        meta.put("sessionId", sid);
        meta.put("sources", sources);
        try {
            if (answer != null && !answer.isEmpty()) {
                outputStream.write(answer.getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
            }
            String metaJson = "\n___META___\n" + objectMapper.writeValueAsString(meta);
            outputStream.write(metaJson.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            log.info("纯文本流式完成，共 {} 字符，{} 个来源", answer.length(), sources.size());
        } catch (IOException e) {
            log.warn("元数据写入响应失败(响应可能已关闭/超时), sessionId={}, 但数据已保存", sid);
        }
    }

}
