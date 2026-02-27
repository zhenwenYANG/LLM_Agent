package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsAgentVoiceDevice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsAgentVoiceDeviceMapper {

    /**
     * 根据智能体ID查询绑定记录
     */
    CsAgentVoiceDevice selectByAgentId(@Param("agentId") Long agentId);

    /**
     * 查询同时绑定了设备和音色的记录（device_id、voice_id 均非空）
     */
    List<CsAgentVoiceDevice> selectAllWithDeviceAndVoice();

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
     * 根据设备ID查询绑定记录（一个设备只能绑定一个智能体）
     */
    CsAgentVoiceDevice selectByDeviceId(@Param("deviceId") String deviceId);

    /**
     * 统计设备被智能体绑定的数量
     */
    int countByDeviceId(@Param("deviceId") String deviceId);

    /**
     * 统计音色被智能体绑定的数量
     */
    int countByVoiceId(@Param("voiceId") String voiceId);
}
