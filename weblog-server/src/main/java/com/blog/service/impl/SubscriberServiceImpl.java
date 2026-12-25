package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.dto.SubscriberSubscribeDTO;
import com.blog.entity.Subscriber;
import com.blog.exception.BusinessException;
import com.blog.mapper.SubscriberMapper;
import com.blog.service.ISubscriberService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class SubscriberServiceImpl extends ServiceImpl<SubscriberMapper, Subscriber> implements ISubscriberService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void subscribe(SubscriberSubscribeDTO dto) {
        String email = dto.getEmail() == null ? "" : dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (email.isEmpty() || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }

        LocalDateTime now = LocalDateTime.now();
        Subscriber exist = this.getOne(new LambdaQueryWrapper<Subscriber>()
                .eq(Subscriber::getEmail, email)
                .eq(Subscriber::getIsDeleted, 0));
        if (exist != null) {
            if (exist.getStatus() != null && exist.getStatus() == 1) {
                // 幂等：已订阅直接返回，不新增行、不刷新 token
                return;
            }
            // 曾退订：恢复订阅并刷新不可枚举 token
            Subscriber update = new Subscriber();
            update.setId(exist.getId());
            update.setStatus(1);
            update.setUnsubscribeToken(UUID.randomUUID().toString().replace("-", ""));
            update.setSubscribeTime(now);
            update.setUnsubscribeTime(null);
            update.setUpdateTime(now);
            this.updateById(update);
            return;
        }

        Subscriber subscriber = new Subscriber();
        subscriber.setEmail(email);
        subscriber.setUnsubscribeToken(UUID.randomUUID().toString().replace("-", ""));
        subscriber.setStatus(1);
        subscriber.setSubscribeTime(now);
        subscriber.setIsDeleted(0);
        subscriber.setCreateTime(now);
        subscriber.setUpdateTime(now);
        this.save(subscriber);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean unsubscribeByToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        Subscriber subscriber = this.getOne(new LambdaQueryWrapper<Subscriber>()
                .eq(Subscriber::getUnsubscribeToken, token.trim())
                .eq(Subscriber::getIsDeleted, 0));
        if (subscriber == null || (subscriber.getStatus() != null && subscriber.getStatus() == 0)) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        Subscriber update = new Subscriber();
        update.setId(subscriber.getId());
        update.setStatus(0);
        update.setUnsubscribeTime(now);
        update.setUpdateTime(now);
        this.updateById(update);
        return true;
    }

    @Override
    public List<Subscriber> listActiveSubscribers() {
        return this.list(new LambdaQueryWrapper<Subscriber>()
                .eq(Subscriber::getStatus, 1)
                .eq(Subscriber::getIsDeleted, 0)
                .orderByAsc(Subscriber::getId));
    }
}
