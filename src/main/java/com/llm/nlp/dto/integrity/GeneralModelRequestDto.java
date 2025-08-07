package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * 请求通用大模型任务的DTO，包括摘要和翻译。
 */
@Data
public class GeneralModelRequestDto {
    /**
     * 任务类型：summary 或 translate
     */
    private String type;

    /**
     * 需要处理的文本内容
     */
    private String text;

    /**
     * 目标语言缩写，仅在翻译任务时有效，默认 zh
     */
    private String targetLang = "zh";
}
