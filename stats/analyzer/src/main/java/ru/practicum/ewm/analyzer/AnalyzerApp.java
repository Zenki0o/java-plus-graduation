package ru.practicum.ewm.analyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.ConfigurableApplicationContext;
import ru.practicum.ewm.analyzer.kafka.AnalyzerConsumers;

@SpringBootApplication
@EnableDiscoveryClient
public class AnalyzerApp {
    public static void main(String[] args) throws InterruptedException {
        ConfigurableApplicationContext context = SpringApplication.run(AnalyzerApp.class, args);
        AnalyzerConsumers consumers = context.getBean(AnalyzerConsumers.class);
        Thread similarityThread = new Thread(consumers.similarities(), "SimilarityHandler");
        similarityThread.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            consumers.actions().wakeup();
            consumers.similarities().wakeup();
        }, "analyzer-shutdown"));
        try {
            consumers.actions().run();
        } finally {
            consumers.similarities().wakeup();
            similarityThread.join(5_000);
            context.close();
        }
    }
}
