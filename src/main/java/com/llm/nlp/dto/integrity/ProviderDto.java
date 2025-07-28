package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProviderDto {
    private Long id;
    private String name;        // 服务名称
    private Integer status;     // 状态：0启用，1不启用
    private String type;        // 服务商类型
    private String apiKey;      // API KEY
    private String apiHost;     // API HOST
    private String imageUrl;    // 图片地址
    private LocalDateTime createTime;
} 