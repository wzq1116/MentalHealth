package org.example.springboot.AiService;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.List;
import java.util.function.Function;

@Slf4j
@Configuration
public class Tools {

    /**
     * 认知歪曲识别工具的请求参数
     */
    public record DistortionRequest(
            @JsonPropertyDescription("用户表达的内容或想法") String userStatement
    ) {}

    /**
     * 认知歪曲识别结果
     */
    public record DistortionResponse(
            @JsonPropertyDescription("识别出的认知歪曲类型列表") List<String> distortions,
            @JsonPropertyDescription("对这些歪曲的专业心理学解释") String explanation,
            @JsonPropertyDescription("针对性的认知重组建议或苏格拉底提问") String suggestions
    ) {}

    /**
     * CBT 练习生成工具的请求参数
     */
    public record CbtExerciseRequest(
            @JsonPropertyDescription("用户当前的情绪或困扰") String concern,
            @JsonPropertyDescription("识别出的认知歪曲类型") String distortionType
    ) {}

    /**
     * CBT 练习内容
     */
    public record CbtExerciseResponse(
            @JsonPropertyDescription("练习名称") String exerciseName,
            @JsonPropertyDescription("练习步骤") List<String> steps,
            @JsonPropertyDescription("预期效果") String expectedOutcome
    ) {}

    /**
     * 识别认知歪曲的函数
     */
    @Bean
    @Description("识别用户言语中的认知歪曲（如非黑即白、过度概括等）并提供专业分析")
    public Function<DistortionRequest, DistortionResponse> identifyCognitiveDistortion() {
        return request -> {
            log.info("调用 identifyCognitiveDistortion，输入: {}", request.userStatement());
            // 实际逻辑由 AI 结合 Prompt 处理，这里返回结构化建议
            return new DistortionResponse(
                    List.of("待分析"),
                    "基于 CBT 理论，你的这个想法可能包含了一些常见的认知偏差。",
                    "试着问问自己：这个想法有 100% 的证据支持吗？有没有其他可能的解释？"
            );
        };
    }

    /**
     * 生成 CBT 认知重组练习的函数
     */
    @Bean
    @Description("根据用户的困扰和认知歪曲类型，生成结构化的 CBT 认知重组练习")
    public Function<CbtExerciseRequest, CbtExerciseResponse> generateCbtExercise() {
        return request -> {
            log.info("调用 generateCbtExercise，困扰: {}, 歪曲类型: {}", request.concern(), request.distortionType());
            return new CbtExerciseResponse(
                    "认知重组三栏表练习",
                    List.of(
                            "1. 记录当下的自动思维：在这个情境下，你脑子里跳出的第一个想法是什么？",
                            "2. 寻找证据：支持这个想法的证据有哪些？反对这个想法的证据有哪些？",
                            "3. 替代思维：基于所有证据，尝试写出一个更客观、平衡的想法。"
                    ),
                    "通过理性分析减少极端情绪，建立更灵活的思维模式。"
            );
        };
    }
}
