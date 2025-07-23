package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.service.integrity.KnowledgeFileService;
import com.llm.nlp.service.integrity.MinioService;
import com.llm.nlp.dto.integrity.KnowledgeFileDto;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.BeanUtils;

import java.time.LocalDateTime;

@Service
public class KnowledgeFileServiceImpl implements KnowledgeFileService {

    @Resource
    private MinioService minioService;
    @Resource
    private CsKnowledgeFileMapper knowledgeFileMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String uploadKnowledgeFile(Long knowledgeBaseId, MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        String objectUrl = minioService.uploadKnowledgeFile(file);

        CsKnowledgeFile record = new CsKnowledgeFile();
        record.setKnowledgeBaseId(knowledgeBaseId);
        record.setFileName(file.getOriginalFilename());
        record.setFilePath(objectUrl);
        record.setCreateTime(LocalDateTime.now());
        double sizeKb = file.getSize() / 1024.0;
        java.math.BigDecimal bd = new java.math.BigDecimal(sizeKb).setScale(2, java.math.RoundingMode.HALF_UP);
        record.setFileSize(bd.doubleValue());

        knowledgeFileMapper.insert(record);
        return objectUrl;
    }

    @Override
    public java.util.List<KnowledgeFileDto> getFiles(Long knowledgeBaseId) {
        java.util.List<CsKnowledgeFile> list = knowledgeFileMapper.selectByKnowledgeBaseId(knowledgeBaseId);
        java.util.List<KnowledgeFileDto> result = new java.util.ArrayList<>();
        for (CsKnowledgeFile item : list) {
            KnowledgeFileDto dto = new KnowledgeFileDto();
            BeanUtils.copyProperties(item, dto);
            result.add(dto);
        }
        return result;
    }
} 