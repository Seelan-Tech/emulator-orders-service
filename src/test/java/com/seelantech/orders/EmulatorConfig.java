package com.seelantech.orders;

import com.seelantech.testcontainers.emulator.EmulatorContainer;
import java.net.URI;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistrar;
import software.amazon.awssdk.http.TlsTrustManagersProvider;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sqs.SqsClient;

/** Runs the service against a throwaway emulator, for tests and for {@code ./gradlew bootTestRun}. */
@TestConfiguration(proxyBeanMethods = false)
class EmulatorConfig {

    // Spring Boot starts and stops container beans. Set emulator.console.url to watch it in Emulator Console.
    @Bean
    EmulatorContainer emulator(Environment environment) {
        EmulatorContainer emulator = new EmulatorContainer();
        String console = environment.getProperty("emulator.console.url");
        return console == null ? emulator : emulator.withConsole(URI.create(console));
    }

    @Bean
    DynamicPropertyRegistrar emulatorProperties(EmulatorContainer emulator) {
        return registry -> {
            registry.add("app.aws.region", emulator::getRegion);
            registry.add("app.aws.endpoint", emulator::getEndpoint);
            registry.add("app.aws.access-key", emulator::getAccessKey);
            registry.add("app.aws.secret-key", emulator::getSecretKey);
        };
    }

    @Bean
    TlsTrustManagersProvider emulatorTrust(EmulatorContainer emulator) {
        return emulator::getTrustManagers;
    }

    @Bean
    ApplicationRunner createResources(S3Client s3, SqsClient sqs, Environment environment) {
        return args -> {
            s3.createBucket(r -> r.bucket(environment.getRequiredProperty("app.orders.bucket")));
            sqs.createQueue(r -> r.queueName(environment.getRequiredProperty("app.orders.queue")));
        };
    }
}
