package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsAgentModelConfig {
    private Long id;

    private Long agentId;

    private Long modelId;

    private Double temperature;    // 模型温度，控制输出的随机性，范围0-2，默认1.0

    private Double topP;          // 控制输出的多样性，范围0-1，默认1
    private Integer maxContext;   // 上下文数量，每次对话会的历史消息数量，范围1-20，默认5

    private Integer maxTokens;    // 最大Token数量

    private Boolean streamOutput; // 是否启用流式输出

    private String customParams;  // 自定义参数，JSON格式

    private String model; // 对应cs_provider_model表的model_id，用于标识模型字符串

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 