package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.service.integrity.AgentChatService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 对接外部聊天接口，接受 agentId 和 msg 并返回回复。
 */
@RestController
@RequestMapping("/api/integrity/agent-chat")
public class AgentChatController {

    @Resource
    private AgentChatService agentChatService;

    /**
     * POST  /chat
     * 请求体 JSON: {"agentId":123, "msg":"hello"}
     */
    @PostMapping("/chat")
    public ApiResult<String> chat(@RequestBody Map<String, Object> payload) {
        Object aidObj = payload.get("agentId");
        Object msgObj = payload.get("msg");
        if (aidObj == null || msgObj == null) {
            return ApiResult.error("agentId 和 msg 不能为空");
        }
        Long agentId;
        try {
            agentId = Long.valueOf(String.valueOf(aidObj));
        } catch (NumberFormatException e) {
            return ApiResult.error("agentId 非法");
        }
        String msg = String.valueOf(msgObj);
        try {
            String reply = agentChatService.chat(agentId, msg);
            return ApiResult.success(reply);
        } catch (Exception e) {
            return ApiResult.error(e.getMessage());
        }
    }

    /**
     * 微信回调专用：POST XML -> XML
     * URL: /api/integrity/agent-chat/chat/{agentId}
     * Content-Type: text/xml 或 application/xml
     */
    @PostMapping(value = "/chat/{agentId}", consumes = {"application/xml", "text/xml"}, produces = "application/xml; charset=UTF-8")
    public String chatXml(@PathVariable Long agentId, @RequestBody String xmlBody) {
        if (agentId == null) {
            return ""; // 返回空串表示不处理
        }

        String fromUser;
        String toUser;
        String content;
        try {
            javax.xml.parsers.DocumentBuilderFactory factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            factory.setExpandEntityReferences(false);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            javax.xml.parsers.DocumentBuilder builder = factory.newDocumentBuilder();
            org.w3c.dom.Document doc = builder.parse(new org.xml.sax.InputSource(new java.io.StringReader(xmlBody)));
            fromUser = getText(doc, "FromUserName");
            toUser = getText(doc, "ToUserName");
            String msgType = getText(doc, "MsgType");
            if (!"text".equalsIgnoreCase(msgType)) {
                // 非文本类型返回固定回复
                content = "暂时只支持文本消息~";
            } else {
                content = getText(doc, "Content");
            }
        } catch (Exception e) {
            // 解析失败返回空串，微信不重试
            return "";
        }

        // 调用智能体
        String reply;
        try {
            reply = agentChatService.chat(agentId, content);
        } catch (Exception e) {
            reply = "系统繁忙，请稍后再试";
        }

        long now = System.currentTimeMillis() / 1000;
        String respXml = "<xml>" +
                "<ToUserName><![CDATA[" + fromUser + "]]></ToUserName>" +
                "<FromUserName><![CDATA[" + toUser + "]]></FromUserName>" +
                "<CreateTime>" + now + "</CreateTime>" +
                "<MsgType><![CDATA[text]]></MsgType>" +
                "<Content><![CDATA[" + reply + "]]></Content>" +
                "</xml>";
        return respXml;
    }

    private String getText(org.w3c.dom.Document doc, String tag) {
        org.w3c.dom.NodeList list = doc.getElementsByTagName(tag);
        if (list == null || list.getLength() == 0) return "";
        return list.item(0).getTextContent();
    }
}
