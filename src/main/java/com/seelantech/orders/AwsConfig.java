package com.seelantech.orders;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.awscore.client.builder.AwsClientBuilder;
import software.amazon.awssdk.core.client.builder.SdkSyncClientBuilder;
import software.amazon.awssdk.core.client.config.SdkAdvancedClientOption;
import software.amazon.awssdk.http.TlsTrustManagersProvider;
import software.amazon.awssdk.http.apache5.Apache5HttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
class AwsConfig {

    private final AwsProperties properties;

    // Absent in production. Tests supply one to trust the emulator's certificate.
    private final ObjectProvider<TlsTrustManagersProvider> trustManagers;

    AwsConfig(AwsProperties properties, ObjectProvider<TlsTrustManagersProvider> trustManagers) {
        this.properties = properties;
        this.trustManagers = trustManagers;
    }

    @Bean
    S3Client s3Client() {
        return configure(S3Client.builder()).build();
    }

    @Bean
    SqsClient sqsClient() {
        return configure(SqsClient.builder()).build();
    }

    private <B extends AwsClientBuilder<B, C> & SdkSyncClientBuilder<B, C>, C> B configure(B builder) {
        Apache5HttpClient.Builder http = Apache5HttpClient.builder();
        trustManagers.ifAvailable(http::tlsTrustManagersProvider);
        builder.httpClientBuilder(http).region(Region.of(properties.region()));
        if (properties.endpoint() != null) {
            builder.endpointOverride(properties.endpoint())
                    .overrideConfiguration(c -> c.putAdvancedOption(
                            SdkAdvancedClientOption.DISABLE_HOST_PREFIX_INJECTION, true));
        }
        if (properties.accessKey() != null) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())));
        }
        return builder;
    }
}
