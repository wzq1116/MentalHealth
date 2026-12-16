package org.example.springboot.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.transformers.TransformersEmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;

import java.io.File;

@Configuration
public class ChatClientConfig {
    public static final Integer MAX_MEMORY_MESSAGE_SIZE = 30;
    public static final String DEFAULT_SYSTEM = "你是一个专业的心理疏导师，温和耐心，善于倾听，能够提供专业的心理支持和建议。";

    @Value("${spring.ai.openai.vectorstore.simple.store-file:./vector_store.json}")
    private String vectorStorePath;

    @Bean
    public ChatMemory chatMemory() {
        return new InMemoryChatMemory();
    }

    // ====================== 完全适配你版本的本地模型 ======================
    @Bean
    public EmbeddingModel embeddingModel() {
        TransformersEmbeddingModel embeddingModel = new TransformersEmbeddingModel();
        // 只设置本地文件，不走GitHub，完美兼容你的版本
        embeddingModel.setModelResource(new FileSystemResource("C:/Users/mario/.cache/spring-ai/onnx/all-MiniLM-L6-v2/model.onnx"));
        embeddingModel.setTokenizerResource(new FileSystemResource("C:/Users/mario/.cache/spring-ai/onnx/all-MiniLM-L6-v2/tokenizer.json"));
        return embeddingModel;
    }

    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();
        File file = new File(vectorStorePath);
        if (file.exists()) {
            vectorStore.load(file);
        }
        return vectorStore;
    }

    @Bean("open-ai")
    public ChatClient openAiChatClient(OpenAiChatModel openAiChatModel) {
        return ChatClient.builder(openAiChatModel)
                .defaultAdvisors(new MessageChatMemoryAdvisor(chatMemory()))
                .defaultFunctions("identifyCognitiveDistortion", "generateCbtExercise")
                .defaultSystem(DEFAULT_SYSTEM)
                .build();
    }
}