package com.llm.nlp.service.integrity.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llm.nlp.config.MinerUProperties;
import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.service.integrity.KnowledgeFileService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class UploadConcurrencyWatchdog {

    private static final Logger log = LoggerFactory.getLogger(UploadConcurrencyWatchdog.class);

    @Resource
    private CsKnowledgeFileMapper knowledgeFileMapper;

    @Resource
    private MinerUProperties minerUProperties;

    @Resource
    private KnowledgeFileService knowledgeFileService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 每30秒扫描一次，规则：
    // - 调用第三方用 job_id 查询，若 status=finished，则释放1个并移除跟踪
    // - 或者记录上传时间超过1小时也释放
    // - 判断是否仍在处理从数据库查询记录（不依赖缓存）
    @Scheduled(fixedDelay = 10000L)
    public void sweepAndReleaseByStatusOrTimeout() {
        try {
            // 从数据库查询24小时内仍未填充的记录，作为当前在处理的候选集合
            java.time.LocalDateTime threshold = java.time.LocalDateTime.now().minusHours(1);
            List<CsKnowledgeFile> pending = knowledgeFileMapper.selectPendingWithin24h(threshold);
            if (pending == null || pending.isEmpty()) return;
            int released = 0;

            for (CsKnowledgeFile rec : pending) {
                String jobId = rec.getMinerId();
                if (jobId == null || jobId.isBlank()) continue;
                // 查询第三方状态；如果 finished，则直接走服务端“完成并入库”的同一路径
                try {
                    String api = minerUProperties.getBaseUrl() + minerUProperties.getGetAsyncResultPrefix() + jobId;
                    org.springframework.web.client.RestTemplate rt = new org.springframework.web.client.RestTemplate();
                    String respStr = rt.getForObject(api, String.class);
                    if (respStr != null) {
                        JsonNode root = objectMapper.readTree(respStr);
                        String status = root.has("status") ? root.get("status").asText() : "";
                        if ("finished".equalsIgnoreCase(status)) {
                            try {
                                // 直接调用服务逻辑来拉取5个接口并入库，确保DB不为空
                                knowledgeFileService.finalizeJobFromThirdParty(jobId);
                                released++;
                            } catch (Exception finishEx) {
                                // 即使入库失败也不阻塞后续任务
                                log.warn("Watchdog finalize failed for job_id={}, err={}", jobId, finishEx.toString());
                            }
                        }
                    }
                } catch (Exception ex) {
                    // 忽略单个查询异常，避免影响整体扫描
                    log.debug("Watchdog status check failed for job_id={}, err={}", jobId, ex.toString());
                }
            }

            if (released > 0) {
                log.info("UploadConcurrencyWatchdog released {} upload slots (finished or >1h).", released);
            }
        } catch (Throwable t) {
            log.error("UploadConcurrencyWatchdog sweep error", t);
        }
    }
}