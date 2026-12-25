package com.blog.utils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MailNotifier {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String from;

    @Value("${alert.email:}")
    private String to;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    /**
     * 发送告警邮件
     */
    public boolean sendAlert(String ruleName, String logLevel, int triggerCount, int threshold, String errorMessage) {
        if (to == null || to.isBlank()) {
            log.warn("告警邮箱未配置（alert.email），跳过邮件通知");
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("[WeBlog 告警] " + ruleName);
            message.setText("服务名称：weblog-server\n"
                    + "告警规则：" + ruleName + "\n"
                    + "触发时间：" + java.time.LocalDateTime.now() + "\n"
                    + "日志级别：" + logLevel + "\n"
                    + "触发数量：" + triggerCount + " 条（阈值 " + threshold + " 条）\n"
                    + "最近错误：" + (errorMessage != null ? errorMessage : "无") + "\n\n"
                    + "请及时登录后台查看详情。");
            mailSender.send(message);
            log.info("告警邮件发送成功: {}", ruleName);
            return true;
        } catch (Exception e) {
            log.error("告警邮件发送失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 发送新文章通知给单个订阅者（逐封发送，收件人互相不可见）。
     *
     * <p>发送失败仅记录 error 日志并返回 false，不抛异常，保证批量群发时单条失败隔离、
     * 不影响文章发布主流程与其余订阅者。</p>
     */
    public boolean sendArticleNotification(String toEmail, String subject, String articleTitle,
                                           String articleUrl, String unsubscribeUrl) {
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("文章通知收件人为空，跳过发送: subject={}", subject);
            return false;
        }
        String sender = (from != null && !from.isBlank()) ? from : mailUsername;
        if (sender == null || sender.isBlank()) {
            log.warn("spring.mail.username 未配置，跳过文章通知: to={}", toEmail);
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(toEmail);
            message.setSubject(subject != null && !subject.isBlank() ? subject : "[WeBlog 新文章] " + articleTitle);
            message.setText("博客发布了新文章：《" + articleTitle + "》\n\n"
                    + "阅读地址：" + articleUrl + "\n\n"
                    + "如不再希望接收此类通知，请点击退订：" + unsubscribeUrl + "\n");
            mailSender.send(message);
            log.info("文章通知邮件发送成功: to={}, articleTitle={}", toEmail, articleTitle);
            return true;
        } catch (Exception e) {
            log.error("文章通知邮件发送失败: to={}, error={}", toEmail, e.getMessage());
            return false;
        }
    }
}
