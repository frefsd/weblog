package com.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 星图项目表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("project")
public class Project implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 项目名称 */
    private String name;

    /** 项目简介 */
    private String description;

    /** 技术栈（逗号分隔存储，输出为 List<String>） */
    private String techStack;

    /** 状态：developing/maintained/completed/archived */
    private String status;

    /** GitHub 链接 */
    private String githubUrl;

    /** 封面地址 */
    private String coverUrl;

    /** 排序值（升序） */
    private Integer sortOrder;

    private Integer isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
