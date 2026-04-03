package com.signlearn.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;
import java.io.FileInputStream;
import java.io.IOException;

/**
 * FirebaseConfig — khởi tạo Firebase Admin SDK khi app start.
 *
 * Chỉ kích hoạt khi firebase.enabled=true (production).
 * Dev có thể tắt bằng firebase.enabled=false trong application.yml.
 */
@Configuration
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")
@Slf4j
public class FirebaseConfig {

    @Value("${firebase.credentials-path}")
    private String credentialsPath;

    @PostConstruct
    public void initialize() {
        try {
            if (FirebaseApp.getApps().isEmpty()) {
                FileInputStream serviceAccount = new FileInputStream(credentialsPath);
                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                        .build();
                FirebaseApp.initializeApp(options);
                log.info("Firebase Admin SDK đã khởi tạo thành công");
            }
        } catch (IOException e) {
            log.error("Không thể khởi tạo Firebase: {}. " +
                    "Kiểm tra đường dẫn credentials-path trong application.yml", e.getMessage());
        }
    }
}