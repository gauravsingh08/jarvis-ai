package com.gaurav.jarvis;

import com.gaurav.jarvis.advancededitor.config.AdvancedEditorProperties;
import com.gaurav.jarvis.config.EmbeddingProperties;
import com.gaurav.jarvis.config.ImageGenerationProperties;
import com.gaurav.jarvis.config.KnowledgeProperties;
import com.gaurav.jarvis.config.MemoryProperties;
import com.gaurav.jarvis.config.VectorProperties;
import com.gaurav.jarvis.config.VisionProperties;
import com.gaurav.jarvis.config.VoiceProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
        MemoryProperties.class,
        EmbeddingProperties.class,
        VectorProperties.class,
        KnowledgeProperties.class,
        VisionProperties.class,
        ImageGenerationProperties.class,
        AdvancedEditorProperties.class,
        VoiceProperties.class
})
public class JarvisApplication {

    public static void main(String[] args) {
        SpringApplication.run(JarvisApplication.class, args);
    }
}
