package com.blog.ai.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * AI 模块配置。
 *
 * <p>DeepSeek ChatModel / ChatClient.Builder 由 Spring AI Starter 自动装配，
 * 这里只负责绑定记忆配置并扫描 {@code ai_chat_memory} 的 Mapper。</p>
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
@MapperScan("com.blog.ai.mapper")
public class AiConfig {
}
