package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsMiniProgram {
    private Long id;          // 主键
    private String name;      // 小程序名称
    private String url;       // 跳转链接
    private String logo;      // LOGO 地址
    /**
     * 类型：
     *  - official   官方资源
     *  - industry   行业资源
     *  - scientific 科研资源
     *  - custom     我的自定义
     */
    private String type;

    private String appId;    // 业务ID
    /**
     * 启用状态：0=启用 1=禁用
     */
    private Integer status;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 