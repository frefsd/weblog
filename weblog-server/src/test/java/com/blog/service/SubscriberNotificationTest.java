package com.blog.service;

import com.blog.entity.Subscriber;
import com.blog.event.ArticleChangeEvent;
import com.blog.listener.ArticleSubscribeNotificationListener;
import com.blog.utils.MailNotifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** 文章发布 → 订阅者邮件通知的契约联动测试（Mockito，不依赖真实 SMTP） */
class SubscriberNotificationTest {

    private ISubscriberService subscriberService;
    private MailNotifier mailNotifier;
    private ArticleSubscribeNotificationListener listener;

    @BeforeEach
    void setUp() {
        subscriberService = mock(ISubscriberService.class);
        mailNotifier = mock(MailNotifier.class);
        listener = new ArticleSubscribeNotificationListener(subscriberService, mailNotifier);
        ReflectionTestUtils.setField(listener, "siteUrl", "https://www.fanchen.tech");
    }

    private Subscriber subscriber(Long id, String email, String token) {
        Subscriber s = new Subscriber();
        s.setId(id);
        s.setEmail(email);
        s.setUnsubscribeToken(token);
        s.setStatus(1);
        return s;
    }

    @Test
    @DisplayName("CREATED 事件向所有有效订阅者逐封发送通知，含文章链接与退订链接")
    void createdNotifiesAllActiveSubscribers() {
        when(subscriberService.listActiveSubscribers()).thenReturn(List.of(
                subscriber(1L, "a@example.com", "token-a"),
                subscriber(2L, "b@example.com", "token-b")));
        when(mailNotifier.sendArticleNotification(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(true);

        listener.onArticleCreated(new ArticleChangeEvent(42L, "新文章标题", "内容",
                ArticleChangeEvent.ChangeType.CREATED));

        ArgumentCaptor<String> to = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> title = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> articleUrl = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> unsubscribeUrl = ArgumentCaptor.forClass(String.class);
        verify(mailNotifier, times(2)).sendArticleNotification(
                to.capture(), subject.capture(), title.capture(), articleUrl.capture(), unsubscribeUrl.capture());
        assertEquals(List.of("a@example.com", "b@example.com"), to.getAllValues());
        assertEquals("[WeBlog 新文章] 新文章标题", subject.getAllValues().get(0));
        assertEquals("新文章标题", title.getAllValues().get(0));
        assertEquals("https://www.fanchen.tech/article/42", articleUrl.getAllValues().get(0));
        assertEquals("https://www.fanchen.tech/subscriber/unsubscribe?token=token-a", unsubscribeUrl.getAllValues().get(0));
        assertEquals("https://www.fanchen.tech/subscriber/unsubscribe?token=token-b", unsubscribeUrl.getAllValues().get(1));
    }

    @Test
    @DisplayName("UPDATED / DELETED 事件不触发订阅邮件")
    void updatedAndDeletedDoNotNotify() {
        listener.onArticleCreated(new ArticleChangeEvent(42L, "标题", "内容", ArticleChangeEvent.ChangeType.UPDATED));
        listener.onArticleCreated(new ArticleChangeEvent(42L, "标题", null, ArticleChangeEvent.ChangeType.DELETED));

        verifyNoInteractions(subscriberService, mailNotifier);
    }

    @Test
    @DisplayName("单条发送失败或抛异常不影响其余订阅者")
    void singleFailureIsIsolated() {
        when(subscriberService.listActiveSubscribers()).thenReturn(List.of(
                subscriber(1L, "fail-false@example.com", "token-1"),
                subscriber(2L, "throw@example.com", "token-2"),
                subscriber(3L, "ok@example.com", "token-3")));
        when(mailNotifier.sendArticleNotification(eq("fail-false@example.com"), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(false);
        when(mailNotifier.sendArticleNotification(eq("throw@example.com"), anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("SMTP timeout"));
        when(mailNotifier.sendArticleNotification(eq("ok@example.com"), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(true);

        assertDoesNotThrow(() -> listener.onArticleCreated(
                new ArticleChangeEvent(7L, "标题", "内容", ArticleChangeEvent.ChangeType.CREATED)));

        verify(mailNotifier, times(3)).sendArticleNotification(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(mailNotifier).sendArticleNotification(eq("ok@example.com"), anyString(), anyString(),
                eq("https://www.fanchen.tech/article/7"),
                eq("https://www.fanchen.tech/subscriber/unsubscribe?token=token-3"));
    }

    @Test
    @DisplayName("空订阅列表与读取订阅者异常均不抛出")
    void noSubscribersOrReadFailureIsSafe() {
        when(subscriberService.listActiveSubscribers()).thenReturn(List.of());
        assertDoesNotThrow(() -> listener.onArticleCreated(
                new ArticleChangeEvent(1L, "标题", "内容", ArticleChangeEvent.ChangeType.CREATED)));
        verifyNoInteractions(mailNotifier);

        when(subscriberService.listActiveSubscribers()).thenThrow(new RuntimeException("db down"));
        assertDoesNotThrow(() -> listener.onArticleCreated(
                new ArticleChangeEvent(1L, "标题", "内容", ArticleChangeEvent.ChangeType.CREATED)));
        verifyNoInteractions(mailNotifier);
    }

    @Test
    @DisplayName("MailNotifier.sendArticleNotification 发送异常时返回 false 不抛出")
    void mailNotifierIsolatesSendException() {
        org.springframework.mail.javamail.JavaMailSender sender = mock(org.springframework.mail.javamail.JavaMailSender.class);
        doThrow(new RuntimeException("connection timeout")).when(sender).send(any(org.springframework.mail.SimpleMailMessage.class));
        MailNotifier notifier = new MailNotifier(sender);
        ReflectionTestUtils.setField(notifier, "from", "blog@example.com");

        assertFalse(notifier.sendArticleNotification("a@example.com", "[WeBlog 新文章] T", "T",
                "https://www.fanchen.tech/article/1", "https://www.fanchen.tech/subscriber/unsubscribe?token=x"));
    }
}
