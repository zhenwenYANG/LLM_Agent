package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.dto.integrity.DeskDataDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.dto.integrity.KnowledgeFileDto;
import com.llm.nlp.dto.integrity.TemplateDto;
import com.llm.nlp.entity.integrity.*;
import com.llm.nlp.service.integrity.*;
import com.llm.nlp.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/integrity/desk")
public class DeskController {

    @Resource
    private AgentService agentService;

    @Resource
    private CsConfigService csConfigService;

    @Resource
    private ProviderService providerService;

    @Resource
    private ProviderModelService providerModelService;

    @Resource
    private CsMcpConfigService csMcpConfigService;

    @Resource
    private KnowledgeBaseService knowledgeBaseService;

    @Resource
    private KnowledgeFileService knowledgeFileService;

    @Resource
    private CsMiniProgramService csMiniProgramService;
    
    @Resource
    private CsAgentMcpConfigService csAgentMcpConfigService;
    
    @Resource
    private CsAgentModelConfigService csAgentModelConfigService;

    @Resource
    private GroupService groupService;

    @Resource
    private JwtUtil jwtUtil;

    /**
     * 根据用户ID查询智能体列表及全局配置数据
     * 逻辑：用户绑定分组 -> 分组绑定智能体
     * 注意：分组绑定不限时，需要查出所有智能体列表
     * 同时返回全局配置数据：setting、providers(含models)、mcpServers、knowledgeBases(含files)、minApps
     */
    @GetMapping("/config")
    public ApiResult<DeskDataDto> getAgentsByUser(HttpServletRequest request) {
        // 获取token
        String userId = "0";
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            Claims claimsFromToken = jwtUtil.getClaimsFromToken(token);
            userId = claimsFromToken.get("userId").toString();
        }

        DeskDataDto deskData = new DeskDataDto();

        try {
            // 1. 根据用户查询智能体列表
            List<AgentDto> userAgents = agentService.getAgentsByUserId(Long.parseLong(userId));
            List<DeskDataDto.AgentWithBindingsDto> agentWithBindingsList = new ArrayList<>();

            if (userAgents != null && !userAgents.isEmpty()) {
                for (AgentDto agent : userAgents) {
                    DeskDataDto.AgentWithBindingsDto agentWithBindings = new DeskDataDto.AgentWithBindingsDto();
                    BeanUtils.copyProperties(agent, agentWithBindings);
                    
                    // 查询智能体绑定的知识库
                    List<KnowledgeBaseDto> boundKnowledgeBases = agentService.getKnowledgeBasesByAgent(agent.getId());
                    agentWithBindings.setKnowledgeBases(boundKnowledgeBases);
                    
                    // 查询智能体绑定的MCP服务ID列表
                    List<String> boundMcpIds = csAgentMcpConfigService.getMcpIdsByAgentId(agent.getId());
                    agentWithBindings.setMcpIds(boundMcpIds);
                    
                    // 查询智能体的模型配置
                    CsAgentModelConfig modelConfig = csAgentModelConfigService.getByAgentId(agent.getId());
                    agentWithBindings.setModelConfig(modelConfig);
                    
                    // 注意：模板信息已经通过 BeanUtils.copyProperties 从 AgentDto 复制过来了
                    
                    agentWithBindingsList.add(agentWithBindings);
                }
            }
            deskData.setUserAgents(agentWithBindingsList);

            // 2. 全局配置
            CsConfig setting = csConfigService.getConfig();
            deskData.setSetting(setting);

            // 3. 供应商列表（包含模型信息）
            List<Provider> providers = providerService.getAllProviders(null);
            List<DeskDataDto.ProviderWithModelsDto> providerWithModelsList = new ArrayList<>();

            if (providers != null && !providers.isEmpty()) {
                for (Provider provider : providers) {
                    DeskDataDto.ProviderWithModelsDto providerWithModels = new DeskDataDto.ProviderWithModelsDto();
                    BeanUtils.copyProperties(provider, providerWithModels);

                    // 获取该供应商下的模型列表
                    List<ProviderModel> models = providerModelService.getProviderModels(provider.getId());
                    providerWithModels.setModels(models);

                    providerWithModelsList.add(providerWithModels);
                }
            }
            deskData.setProviders(providerWithModelsList);

            // 4. MCP服务配置
            CsMcpConfig mcpServers = csMcpConfigService.getConfig();
            deskData.setMcpServers(mcpServers);

            // 5. 知识库列表（根据用户所属分组获取绑定的知识库）
            List<KnowledgeBaseDto> knowledgeBases = new ArrayList<>();
            
            // 查询用户所属的分组
            Group userGroup = groupService.getGroupByUserId(Long.parseLong(userId));
            if (userGroup != null) {
                // 根据分组获取绑定的知识库
                knowledgeBases = groupService.getGroupKnowledges(userGroup.getId());
            }
            
            List<DeskDataDto.KnowledgeBaseWithFilesDto> knowledgeBaseWithFilesList = new ArrayList<>();

            if (knowledgeBases != null && !knowledgeBases.isEmpty()) {
                for (KnowledgeBaseDto kb : knowledgeBases) {
                    DeskDataDto.KnowledgeBaseWithFilesDto kbWithFiles = new DeskDataDto.KnowledgeBaseWithFilesDto();
                    BeanUtils.copyProperties(kb, kbWithFiles);

                    // 获取该知识库下的文件列表
                    List<KnowledgeFileDto> files = knowledgeFileService.getFiles(kb.getId());
                    kbWithFiles.setFiles(files);

                    knowledgeBaseWithFilesList.add(kbWithFiles);
                }
            }
            deskData.setKnowledgeBases(knowledgeBaseWithFilesList);

            // 6. 小程序列表
            List<CsMiniProgram> minApps = csMiniProgramService.listAll(null);
            deskData.setMinApps(minApps);

            return ApiResult.success(deskData, "查询成功");

        } catch (Exception e) {
            return ApiResult.error("查询失败: " + e.getMessage());
        }
    }
} 