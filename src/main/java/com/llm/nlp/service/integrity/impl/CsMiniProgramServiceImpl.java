package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsMiniProgram;
import com.llm.nlp.mapper.integrity.CsMiniProgramMapper;
import com.llm.nlp.service.integrity.CsMiniProgramService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CsMiniProgramServiceImpl implements CsMiniProgramService {

    @Resource
    private CsMiniProgramMapper miniProgramMapper;

    @Override
    @Transactional
    public String addMiniProgram(CsMiniProgram miniProgram) {
        if (miniProgram == null || miniProgram.getName() == null || miniProgram.getUrl() == null || miniProgram.getAppId() == null) {
            return "名称、URL 和业务ID不能为空";
        }
        if (miniProgram.getStatus() == null) {
            miniProgram.setStatus(0);
        }
        miniProgram.setCreateTime(LocalDateTime.now());
        miniProgram.setUpdateTime(LocalDateTime.now());
        miniProgramMapper.insert(miniProgram);
        return null;
    }

    @Override
    @Transactional
    public String updateMiniProgram(CsMiniProgram miniProgram) {
        if (miniProgram == null || miniProgram.getId() == null) {
            return "ID不能为空";
        }
        miniProgram.setUpdateTime(LocalDateTime.now());
        miniProgramMapper.update(miniProgram);
        return null;
    }

    @Override
    @Transactional
    public String deleteMiniProgram(Long id) {
        if (id == null) {
            return "ID不能为空";
        }
        miniProgramMapper.deleteById(id);
        return null;
    }

    @Override
    public CsMiniProgram getById(Long id) {
        return miniProgramMapper.selectById(id);
    }

    @Override
    public List<CsMiniProgram> listAll(String name) {
        return miniProgramMapper.selectAll(name);
    }
} 