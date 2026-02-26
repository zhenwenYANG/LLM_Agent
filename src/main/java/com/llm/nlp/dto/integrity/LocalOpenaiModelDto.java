package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * 本地数据库中 type=openai 的模型信息（cs_provider_model JOIN cs_provider）
 */
@Data
public class LocalOpenaiModelDto {
    private String group;
    private String modelName;
    private String modelId;
    private String apiHost;
    private String apiKey;
    private String type;
}
