package com.blog.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 智能问答模块的配置属性绑定类。
 *
 * <p>只保留会话记忆相关配置；DeepSeek 模型、API Key、base-url 统一由
 * Spring AI 的 {@code spring.ai.deepseek.*} 管理。</p>
 */
@Data
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** 聊天记忆配置（历史对话轮数、会话超时） */
    private ChatMemory chatMemory = new ChatMemory();

    @Data
    public static class ChatMemory {
        /**
         * 每次对话携带的历史轮数（用户+AI 算一轮）。
         * <p>历史记录存储在 MySQL {@code ai_chat_memory} 表中。</p>
         */
        private int maxRounds = 5;

        /**
         * 会话过期时间（秒）。超过此时间未活跃的会话视为过期。
         */
        private int sessionTimeoutSeconds = 21600;
    }
}
