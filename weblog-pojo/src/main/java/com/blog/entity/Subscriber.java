package com.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 邮件订阅者表 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("subscriber")
public class Subscriber implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 订阅邮箱（小写归一） */
    private String email;

    /** 不可枚举退订令牌（UUID） */
    private String unsubscribeToken;

    /** 1=已订阅 0=已退订 */
    private Integer status;

    private LocalDateTime subscribeTime;

    private LocalDateTime unsubscribeTime;

    private Integer isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
