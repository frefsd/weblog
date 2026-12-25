package com.blog.service;

import com.blog.dto.SubscriberSubscribeDTO;
import com.blog.entity.Subscriber;

import java.util.List;

/** 邮件订阅服务 */
public interface ISubscriberService {
    /** 匿名订阅（幂等；退订过可重新订阅并刷新 token） */
    void subscribe(SubscriberSubscribeDTO dto);

    /** 按退订令牌退订；非法/已退订令牌返回 false，不抛异常 */
    boolean unsubscribeByToken(String token);

    /** 读取全部有效订阅者（仅内部通知使用，绝不通过接口暴露） */
    List<Subscriber> listActiveSubscribers();
}
