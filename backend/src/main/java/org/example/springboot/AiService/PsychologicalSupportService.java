package org.example.springboot.AiService;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.example.springboot.DTO.response.ConsultationMessageResponseDTO;
import org.example.springboot.DTO.command.ConsultationSessionCreateDTO;
import org.example.springboot.entity.ConsultationSession;
import org.example.springboot.entity.CrisisInterventionRecord;
import org.example.springboot.mapper.CrisisInterventionRecordMapper;
import org.example.springboot.service.ConsultationMessageService;
import org.example.springboot.service.ConsultationSessionService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * 流式心理疏导智能对话机器人服务
 * 基于Spring AI实现的流式心理疏导系统
 * 提供连续对话、实时风险评估、会话管理等功能
 */
@Slf4j
@Service
public class PsychologicalSupportService {

    @Autowired
    @Qualifier("open-ai")
    private ChatClient chatClient;

    @Autowired
    private ChatMemory chatMemory;

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private ConsultationSessionService consultationSessionService;

    @Autowired
    private ConsultationMessageService consultationMessageService;

    @Autowired
    private CrisisInterventionRecordMapper crisisInterventionRecordMapper;

    /**
     * 开始新的心理疏导会话
     *
     * @param userId 用户ID
     * @param createDTO 创建DTO
     * @return 会话信息
     */
    public StructOutPut.StreamChatSession startChatSession(Long userId, ConsultationSessionCreateDTO createDTO) {
        log.info("开始新的心理疏导会话，用户: {}", userId);

        try {
            // 创建数据库会话记录
            ConsultationSession dbSession = consultationSessionService.createSession(userId, createDTO);
            
            // 保存初始用户消息到数据库
            consultationMessageService.saveUserMessage(dbSession.getId(), createDTO.getInitialMessage(), null);

            // 创建会话ID（使用数据库会话ID）
            String sessionId = "session_" + dbSession.getId();
            String conversationId = generateConversationId(sessionId);

            // 创建会话信息
            StructOutPut.StreamChatSession session = new StructOutPut.StreamChatSession(
                    sessionId,
                    userId,
                    createDTO.getInitialMessage(),
                    System.currentTimeMillis(),
                    System.currentTimeMillis() + 86400000L, // 24小时过期
                    "ACTIVE",
                    new ArrayList<>(),
                    1 // 初始消息计数
            );

            // 添加初始消息到ChatMemory
            if (createDTO.getInitialMessage() != null && !createDTO.getInitialMessage().trim().isEmpty()) {
                List<Message> messages = new ArrayList<>();
                messages.add(new UserMessage(createDTO.getInitialMessage()));
                chatMemory.add(conversationId, messages);
                log.info("初始消息已添加到ChatMemory，conversationId: {}", conversationId);
            }

            log.info("心理疏导会话创建成功，会话ID: {}，数据库会话ID: {}", sessionId, dbSession.getId());
            return session;

        } catch (Exception e) {
            log.error("创建心理疏导会话失败: {}", e.getMessage(), e);
            throw new RuntimeException("创建会话失败: " + e.getMessage());
        }
    }


    /**
     * 流式心理疏导对话
     */
    public Flux<String> streamPsychologicalChat(String sessionId, String userMessage) {
        log.info("开始流式心理疏导对话，会话ID: {}, 用户消息: {}", sessionId, userMessage);

        return Flux.create(sink -> {
            try {
                // 验证数据库会话
                Long dbSessionId = extractSessionId(sessionId);
                if (dbSessionId == null) {
                    sink.error(new RuntimeException("无效的会话ID格式"));
                    return;
                }

                // 验证会话是否存在且活跃
                ConsultationSession dbSession = consultationSessionService.getSessionById(dbSessionId);
                if (dbSession == null) {
                    sink.error(new RuntimeException("会话不存在"));
                    return;
                }



                // 生成conversationId用于ChatMemory
                String conversationId = generateConversationId(sessionId);

                // 保存用户消息到数据库（检查是否为初始消息，避免重复保存）
                try {
                    Integer messageCount = consultationMessageService.getMessageCountBySessionId(dbSessionId);
                    boolean isInitialMessage = false;
                    
                    if (messageCount == 1) {
                        ConsultationMessageResponseDTO lastMessage = consultationMessageService.getLastMessageBySessionId(dbSessionId);
                        if (lastMessage != null && lastMessage.getSenderType() == 1 && 
                            userMessage.equals(lastMessage.getContent())) {
                            isInitialMessage = true;
                            log.info("检测到重复的初始消息，跳过保存");
                        }
                    }
                    
                    if (!isInitialMessage) {
                        consultationMessageService.saveUserMessage(dbSessionId, userMessage, null);
                        log.info("用户消息已保存到数据库");
                    }
                } catch (Exception e) {
                    log.warn("保存用户消息到数据库失败: {}", e.getMessage());
                }

                // 添加用户消息到ChatMemory
                List<Message> userMessages = new ArrayList<>();
                userMessages.add(new UserMessage(userMessage));
                chatMemory.add(conversationId, userMessages);

                // 1. 异步开启情绪分析与风险评估 (并行化优化)
                CompletableFuture<StructOutPut.EmotionAnalysisResult> emotionFuture = CompletableFuture.supplyAsync(() -> {
                    try {
                        log.info("开始异步风险评估，用户消息: {}", userMessage);
                        return analyzeUserEmotion(userMessage);
                    } catch (Exception e) {
                        log.error("情绪分析异步调用失败: {}", e.getMessage());
                        return getDefaultEmotionAnalysis();
                    }
                });

                // 2. 情绪分析完成后处理结果 (异步更新 & 危机检测)
                AtomicBoolean isCrisised = new AtomicBoolean(false);
                Disposable[] chatSubscription = new Disposable[1];
                StringBuilder fullResponse = new StringBuilder();

                emotionFuture.thenAccept(emotionAnalysis -> {
                    // 更新情绪分析到数据库
                    try {
                        JSONObject emotionJson = new JSONObject();
                        emotionJson.set("primaryEmotion", emotionAnalysis.primaryEmotion());
                        emotionJson.set("emotionScore", emotionAnalysis.emotionScore());
                        emotionJson.set("isNegative", emotionAnalysis.isNegative());
                        emotionJson.set("riskLevel", emotionAnalysis.riskLevel());
                        emotionJson.set("keywords", emotionAnalysis.keywords());
                        emotionJson.set("suggestion", emotionAnalysis.suggestion());
                        emotionJson.set("icon", emotionAnalysis.icon());
                        emotionJson.set("label", emotionAnalysis.label());
                        emotionJson.set("riskDescription", emotionAnalysis.riskDescription());
                        emotionJson.set("improvementSuggestions", emotionAnalysis.improvementSuggestions());
                        emotionJson.set("timestamp", emotionAnalysis.timestamp());
                        
                        consultationSessionService.updateLastEmotionAnalysis(dbSessionId, JSONUtil.toJsonStr(emotionJson));
                    } catch (Exception e) {
                        log.warn("更新数据库情绪分析失败: {}", e.getMessage());
                    }

                    // 检查红色危机 (风险等级为 3)
                    if (emotionAnalysis.riskLevel() >= 3) {
                        log.warn("检测到红色危机！执行熔断动作。会话: {}, 风险得分: {}", sessionId, emotionAnalysis.emotionScore());
                        isCrisised.set(true);
                        
                        // 熔断当前的 AI 对话订阅
                        if (chatSubscription[0] != null) {
                            chatSubscription[0].dispose();
                        }

                        // 强制输出危机干预响应 (不再输出 AI 生成的随机内容)
                        sink.next(PromptManage.CRISIS_INTERVENTION_RESPONSE);
                        sink.complete();

                        // 强制持久化到危机干预记录表
                        saveCrisisInterventionRecord(dbSession.getUserId(), dbSessionId, userMessage, emotionAnalysis);
                    }
                });

                // 3. 基于 Vector Store 的相似度检索 (RAG 核心)
                log.info("执行向量库相似度检索: {}", userMessage);
                List<Document> similarDocuments = vectorStore.similaritySearch(
                        SearchRequest.builder()
                                .query(userMessage)
                                .topK(3)
                                .build()
                );
                
                String context = similarDocuments.stream()
                        .map(Document::getText)
                        .collect(Collectors.joining("\n\n"));
                
                log.info("检索到 {} 条相关文献片段", similarDocuments.size());

                // 4. Prompt 增强：使用带 {context} 的 RAG 提示词
                SystemPromptTemplate systemPromptTemplate = new SystemPromptTemplate(PromptManage.RAG_PSYCHOLOGICAL_SUPPORT_SYSTEM_PROMPT);
                Message systemMessage = systemPromptTemplate.createMessage(Map.of("context", context));

                Prompt prompt = new Prompt(List.of(systemMessage));

                // 5. 启动对话流 (受熔断控制)
                chatSubscription[0] = chatClient.prompt(prompt)
                        .user(userMessage)
                        .advisors(advisorSpec -> advisorSpec
                                .param(MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, conversationId))
                        .stream()
                        .content()
                        .doOnNext(fragment -> {
                            if (!isCrisised.get()) {
                                fullResponse.append(fragment);
                                sink.next(fragment);
                            }
                        })
                        .doOnComplete(() -> {
                            if (!isCrisised.get()) {
                                String completeResponse = fullResponse.toString();

                                // 保存AI回复到数据库
                                try {
                                    consultationMessageService.saveAiMessage(dbSessionId, completeResponse, "openai");
                                } catch (Exception e) {
                                    log.warn("保存AI回复到数据库失败: {}", e.getMessage());
                                }

                                // 添加AI回复到ChatMemory
                                List<Message> assistantMessages = new ArrayList<>();
                                assistantMessages.add(new AssistantMessage(completeResponse));
                                chatMemory.add(conversationId, assistantMessages);

                                sink.complete();
                                log.info("流式心理疏导对话完成，会话ID: {}", sessionId);
                            }
                        })
                        .doOnError(error -> {
                            if (!isCrisised.get()) {
                                log.error("流式心理疏导对话异常: {}", error.getMessage(), error);
                                sink.error(error);
                            }
                        })
                        .subscribe();

            } catch (Exception e) {
                log.error("流式心理疏导对话初始化失败: {}", e.getMessage(), e);
                sink.error(e);
            }
        });
    }

    /**
     * 保存危机干预记录
     */
    private void saveCrisisInterventionRecord(Long userId, Long sessionId, String content, StructOutPut.EmotionAnalysisResult analysis) {
        try {
            CrisisInterventionRecord record = CrisisInterventionRecord.builder()
                    .userId(userId)
                    .sessionId(sessionId)
                    .triggerContent(content)
                    .riskLevel(analysis.riskLevel())
                    .emotionAnalysis(JSONUtil.toJsonStr(analysis))
                    .keywords(analysis.keywords() != null ? String.join(",", analysis.keywords()) : "")
                    .createdAt(LocalDateTime.now())
                    .build();
            crisisInterventionRecordMapper.insert(record);
            log.info("危机干预记录已强制持久化，用户ID: {}", userId);
        } catch (Exception e) {
            log.error("保存危机干预记录失败: {}", e.getMessage(), e);
        }
    }


    /**
     * 结束会话
     */
    public boolean endChatSession(String sessionId, Integer moodAfter) {
        try {
            log.info("结束心理疏导会话，会话ID: {}", sessionId);

            // 提取数据库会话ID
            Long dbSessionId = extractSessionId(sessionId);
            if (dbSessionId == null) {
                log.error("无效的会话ID格式: {}", sessionId);
                return false;
            }

            // 获取会话信息以验证用户权限
            ConsultationSession dbSession = consultationSessionService.getSessionById(dbSessionId);
            if (dbSession == null) {
                log.error("会话不存在: {}", dbSessionId);
                return false;
            }



            // 清理ChatMemory中的对话历史
            String conversationId = generateConversationId(sessionId);
            try {
                chatMemory.clear(conversationId);
                log.info("ChatMemory已清理，conversationId: {}", conversationId);
            } catch (Exception e) {
                log.warn("清理ChatMemory失败: {}", e.getMessage());
            }

            log.info("心理疏导会话结束成功，会话ID: {}", sessionId);
            return true;

        } catch (Exception e) {
            log.error("结束心理疏导会话失败: {}", e.getMessage(), e);
            return false;
        }
    }



    /**
     * 从sessionId中提取数据库会话ID
     */
    public Long extractSessionId(String sessionId) {
        try {
            if (sessionId != null && sessionId.startsWith("session_")) {
                String idStr = sessionId.substring("session_".length());
                return Long.parseLong(idStr);
            }
            return null;
        } catch (Exception e) {
            log.error("提取会话ID失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 生成conversationId（ChatMemory使用）
     */
    private String generateConversationId(String sessionId) {
        return "conversation_" + sessionId;
    }







    /**
     * 获取默认的情绪分析结果
     */
    public StructOutPut.EmotionAnalysisResult getDefaultEmotionAnalysis() {
        return new StructOutPut.EmotionAnalysisResult(
                "中性",
                50,  // 情绪强度评分改为百分制
                false,
                0,
                new ArrayList<>(),
                "情绪状态平稳，慢慢来就好",
                "😐",
                "平静",
                "当前情绪状态稳定，无需特别关注",
                List.of("保持规律作息", "适当运动", "与朋友交流"),
                System.currentTimeMillis()
        );
    }




    /**
     * 快速情绪分析
     *
     * @param content 用户内容
     * @return 情绪分析结果
     */
    public StructOutPut.EmotionAnalysisResult analyzeUserEmotion(String content) {
        log.info("开始快速情绪分析");

        try {
            Prompt prompt = new Prompt(List.of(
                    new SystemMessage(PromptManage.EMOTION_ANALYSIS_SYSTEM_PROMPT)
            ));

            StructOutPut.EmotionAnalysisResult result = chatClient
                    .prompt(prompt)
                    .user("请快速分析以下内容的情绪状态：\n" + content)
                    .call()
                    .entity(StructOutPut.EmotionAnalysisResult.class);

            log.info("情绪分析完成: emotion={}, riskLevel={}", result.primaryEmotion(), result.riskLevel());
            return result;

        } catch (Exception e) {
            log.error("情绪分析失败: {}", e.getMessage(), e);
            return getDefaultEmotionAnalysis();
        }
    }







}