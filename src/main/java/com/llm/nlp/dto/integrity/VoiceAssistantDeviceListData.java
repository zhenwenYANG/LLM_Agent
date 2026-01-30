package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.util.List;

/**
 * 设备列表数据（不包含外层包装）
 */
@Data
public class VoiceAssistantDeviceListData {
    private List<VoiceAssistantDeviceListResponse.Device> data;
    private VoiceAssistantDeviceListResponse.Pagination pagination;
}

