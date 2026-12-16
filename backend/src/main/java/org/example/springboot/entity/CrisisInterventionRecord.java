package org.example.springboot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 危机干预记录
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("crisis_intervention_records")
public class CrisisInterventionRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 会话ID
     */
    private Long sessionId;

    /**
     * 触发危机的用户内容
     */
    private String triggerContent;

    /**
     * 风险等级（通常为 3）
     */
    private Integer riskLevel;

    /**
     * 情绪分析结果（JSON 字符串）
     */
    private String emotionAnalysis;

    /**
     * 识别出的关键词
     */
    private String keywords;

    /**
     * 记录创建时间
     */
    private LocalDateTime createdAt;
}
