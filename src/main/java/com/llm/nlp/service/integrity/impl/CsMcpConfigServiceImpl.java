package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsMcpConfig;
import com.llm.nlp.mapper.integrity.CsMcpConfigMapper;
import com.llm.nlp.service.integrity.CsMcpConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CsMcpConfigServiceImpl implements CsMcpConfigService {

    @Autowired
    private CsMcpConfigMapper csMcpConfigMapper;

    @Override
    public CsMcpConfig getConfig() {
        return csMcpConfigMapper.selectOne();
    }

    @Override
    @Transactional
    public void saveOrUpdate(String config) {
        CsMcpConfig existing = getConfig();
        if (existing == null) {
            CsMcpConfig csMcpConfig = new CsMcpConfig();
            csMcpConfig.setConfig(config);
            csMcpConfigMapper.insert(csMcpConfig);
        } else {
            existing.setConfig(config);
            csMcpConfigMapper.update(existing);
        }
    }
} 