package com.team.resources.notification.config;

import com.google.api.gax.grpc.InstantiatingGrpcChannelProvider;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.NoCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

@Configuration
public class FirebaseConfig {

    @Bean
    public Firestore firestore(
            @Value("${firebase.project-id}") String projectId,
            @Value("${firebase.credentials-path:}") String credentialsPath,
            @Value("${firebase.emulator-host:}") String emulatorHost) throws IOException {

        FirestoreOptions.Builder builder = FirestoreOptions.newBuilder().setProjectId(projectId);

        if (emulatorHost != null && !emulatorHost.isBlank()) {
            builder.setEmulatorHost(emulatorHost);
        } else if (credentialsPath != null && !credentialsPath.isBlank())  {
            try (InputStream in = new FileInputStream(credentialsPath)) {
                builder.setCredentials(GoogleCredentials.fromStream(in));
            }
        } else {
            throw new IllegalStateException(
                    "Définis FIRESTORE_EMULATOR_HOST (émulateur) ou FIREBASE_CREDENTIALS (clé Firebase)");
        }
        return builder.build().getService();
    }
}

