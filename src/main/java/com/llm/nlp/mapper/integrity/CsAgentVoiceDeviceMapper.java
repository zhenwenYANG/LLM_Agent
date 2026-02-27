package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsAgentVoiceDevice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CsAgentVoiceDeviceMapper {

    /**
     * 根据智能体ID查询绑定记录
     */
    CsAgentVoiceDevice selectByAgentId(@Param("agentId") Long agentId);

    /**
     * 插入绑定记录
     */
    int insert(CsAgentVoiceDevice entity);

    /**
     * 更新绑定记录
     */
    int update(CsAgentVoiceDevice entity);

    /**
     * 根据智能体ID删除绑定（解绑）
     */
    int deleteByAgentId(@Param("agentId") Long agentId);

    /**
     * 统计设备被智能体绑定的数量
     */
    int countByDeviceId(@Param("deviceId") String deviceId);

    /**
     * 统计音色被智能体绑定的数量
     */
    int countByVoiceId(@Param("voiceId") String voiceId);
}
