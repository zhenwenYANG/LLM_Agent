package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsConfig;

public interface CsConfigService {
    CsConfig getConfig();
    void updateConfig(String config);
    void updateConfig(String config, String intelligentRouting);
} 