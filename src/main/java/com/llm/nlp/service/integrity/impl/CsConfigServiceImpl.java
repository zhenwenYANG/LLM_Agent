package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsConfig;
import com.llm.nlp.mapper.integrity.CsConfigMapper;
import com.llm.nlp.service.integrity.CsConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CsConfigServiceImpl implements CsConfigService {

    @Autowired
    private CsConfigMapper csConfigMapper;

    @Override
    public CsConfig getConfig() {
        return csConfigMapper.selectOne();
    }

    @Override
    @Transactional
    public void updateConfig(String config) {
        CsConfig csConfig = getConfig();
        if (csConfig == null) {
            csConfig = new CsConfig();
            csConfig.setConfig(config);
            csConfigMapper.insert(csConfig);
        } else {
            csConfig.setConfig(config);
            csConfigMapper.update(csConfig);
        }
    }
} 