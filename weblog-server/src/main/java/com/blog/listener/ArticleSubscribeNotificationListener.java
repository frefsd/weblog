package com.blog.listener;

import com.blog.entity.Subscriber;
import com.blog.event.ArticleChangeEvent;
import com.blog.service.ISubscriberService;
import com.blog.utils.MailNotifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * 文章发布（CREATED）→ AFTER_COMMIT 异步群发邮件通知订阅者。
 *
 * <p>仅 CREATED 触发；UPDATED / DELETED 不发信。逐封发送且单条异常隔离，
 * SMTP 不可用或发送失败只记告警日志，绝不影响文章发布主流程与其余订阅者。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleSubscribeNotificationListener {

    private final ISubscriberService subscriberService;
    private final MailNotifier mailNotifier;

    @Value("${seo.site-url:https://www.fanchen.tech}")
    private String siteUrl;

    @Async("mailNotificationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onArticleCreated(ArticleChangeEvent event) {
        if (event == null || event.getType() != ArticleChangeEvent.ChangeType.CREATED) {
            return;
        }
        List<Subscriber> subscribers;
        try {
            subscribers = subscriberService.listActiveSubscribers();
        } catch (Exception e) {
            log.warn("读取邮件订阅者失败，跳过本次文章通知: articleId={}, error={}", event.getArticleId(), e.getMessage());
            return;
        }
        if (subscribers == null || subscribers.isEmpty()) {
            return;
        }

        String baseUrl = siteUrl == null ? "" : siteUrl.replaceAll("/+$", "");
        String articleUrl = baseUrl + "/article/" + event.getArticleId();
        String subject = "[WeBlog 新文章] " + event.getTitle();
        int success = 0;
        int failed = 0;
        for (Subscriber subscriber : subscribers) {
            try {
                String unsubscribeUrl = baseUrl + "/subscriber/unsubscribe?token=" + subscriber.getUnsubscribeToken();
                if (mailNotifier.sendArticleNotification(subscriber.getEmail(), subject,
                        event.getTitle(), articleUrl, unsubscribeUrl)) {
                    success++;
                } else {
                    failed++;
                }
            } catch (Exception e) {
                failed++;
                log.warn("单条文章通知异常隔离: email={}, error={}", subscriber.getEmail(), e.getMessage());
            }
        }
        log.info("文章发布邮件通知完成: articleId={}, 成功={}, 失败={}, 订阅总数={}",
                event.getArticleId(), success, failed, subscribers.size());
    }
}
