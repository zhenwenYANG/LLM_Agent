package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsMcpConfig;

public interface CsMcpConfigService {
    CsMcpConfig getConfig();

    void saveOrUpdate(String config);
} 