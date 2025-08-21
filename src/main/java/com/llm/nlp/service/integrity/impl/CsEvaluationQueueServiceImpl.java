package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.DimensionDto;
import com.llm.nlp.dto.integrity.EvaluationQueueDto;
import com.llm.nlp.entity.integrity.CsEvaluationDimension;
import com.llm.nlp.entity.integrity.CsEvaluationQueue;
import com.llm.nlp.mapper.integrity.CsEvaluationDimensionMapper;
import com.llm.nlp.mapper.integrity.CsEvaluationQueueMapper;
import com.llm.nlp.mapper.integrity.CsChatMessageEvaluationMapper;
import com.llm.nlp.service.integrity.CsEvaluationQueueService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CsEvaluationQueueServiceImpl implements CsEvaluationQueueService {

    @Resource
    private CsEvaluationQueueMapper evaluationQueueMapper;

    @Resource
    private CsEvaluationDimensionMapper evaluationDimensionMapper;

    @Resource
    private CsChatMessageEvaluationMapper messageEvaluationMapper;

    @Override
    @Transactional
    public String add(CsEvaluationQueue record) {
        if (record == null || record.getName() == null || record.getName().isEmpty()) {
            return "名称不能为空";
        }
        // 校验维度ID必须有且合法
        if (record.getDimensionIds() == null || record.getDimensionIds().isEmpty()) {
            return "dimensionIds不能为空";
        }
        if (record.getDimensionIds() != null && !record.getDimensionIds().isEmpty()) {
            List<Long> ids = parseIdCsv(record.getDimensionIds());
            for (Long id : ids) {
                CsEvaluationDimension dim = evaluationDimensionMapper.selectById(id);
                if (dim == null) {
                    return "存在无效的维度ID: " + id;
                }
            }
        }
        record.setCreateTime(LocalDateTime.now());
        evaluationQueueMapper.insert(record);
        return null;
    }

    @Override
    @Transactional
    public String update(CsEvaluationQueue record) {
        if (record == null || record.getId() == null) {
            return "ID不能为空";
        }
        if (record.getName() == null || record.getName().isEmpty()) {
            return "名称不能为空";
        }
        if (record.getDimensionIds() == null || record.getDimensionIds().isEmpty()) {
            return "dimensionIds不能为空";
        }
        if (record.getDimensionIds() != null && !record.getDimensionIds().isEmpty()) {
            List<Long> ids = parseIdCsv(record.getDimensionIds());
            for (Long id : ids) {
                CsEvaluationDimension dim = evaluationDimensionMapper.selectById(id);
                if (dim == null) {
                    return "存在无效的维度ID: " + id;
                }
            }
        }
        evaluationQueueMapper.update(record);
        return null;
    }

    @Override
    @Transactional
    public String delete(Long id) {
        if (id == null) {
            return "ID不能为空";
        }
        evaluationQueueMapper.deleteById(id);
        return null;
    }

    @Override
    public CsEvaluationQueue getById(Long id) {
        return evaluationQueueMapper.selectById(id);
    }

    @Override
    public List<EvaluationQueueDto> listAll(String name) {
        List<EvaluationQueueDto> list = evaluationQueueMapper.selectAllWithDimensions(name);
        for (EvaluationQueueDto dto : list) {
            assembleDimensions(dto);
        }
        return list;
    }

    @Override
    public EvaluationQueueDto getDetail(Long id) {
        EvaluationQueueDto dto = evaluationQueueMapper.selectDtoById(id);
        if (dto == null) {
            return null;
        }
        assembleDimensions(dto);
        return dto;
    }

    @Override
    public List<EvaluationQueueDto> page(String name, int page, int size) {
        int offset = (Math.max(page, 1) - 1) * Math.max(size, 1);
        List<EvaluationQueueDto> list = evaluationQueueMapper.selectPage(name, offset, Math.max(size, 1));
        for (EvaluationQueueDto dto : list) {
            assembleDimensions(dto);

            // 追加关联消息列表（不按状态过滤）
            dto.setMessages(messageEvaluationMapper.listByQueue(dto.getId(), null));
        }
        return list;
    }

    @Override
    public int count(String name) {
        return evaluationQueueMapper.countByName(name);
    }

    private void assembleDimensions(EvaluationQueueDto dto) {
        CsEvaluationQueue raw = evaluationQueueMapper.selectById(dto.getId());
        if (raw == null || raw.getDimensionIds() == null || raw.getDimensionIds().isEmpty()) {
            dto.setDimensions(java.util.Collections.emptyList());
            return;
        }
        List<Long> ids = parseIdCsv(raw.getDimensionIds());
        List<DimensionDto> dims = ids.stream().map(id -> {
            CsEvaluationDimension dim = evaluationDimensionMapper.selectById(id);
            if (dim == null) return null;
            DimensionDto d = new DimensionDto();
            d.setId(dim.getId());
            d.setName(dim.getName());
            return d;
        }).filter(java.util.Objects::nonNull).collect(Collectors.toList());
        dto.setDimensions(dims);
    }

    private List<Long> parseIdCsv(String csv) {
        return Arrays.stream(csv.split(","))
                .filter(s -> s != null && !s.isEmpty())
                .map(String::trim)
                .map(Long::valueOf)
                .collect(Collectors.toList());
    }
}


