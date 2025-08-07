package com.llm.nlp.service.integrity;

/**
 * 通用大模型服务接口，支持摘要和翻译。
 */
public interface GeneralModelService {

    /**
     * 处理文本摘要或翻译。
     *
     * @param type        任务类型：summary 或 translate
     * @param text        文本内容
     * @param targetLang  目标语言（翻译场景），默认为 zh
     * @return 处理后的结果文本
     */
    String handleTask(String type, String text, String targetLang);
}
