package com.seelantech.orders;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Endpoint and keys are only set to point somewhere other than AWS, such as an emulator. */
@ConfigurationProperties("app.aws")
public record AwsProperties(String region, URI endpoint, String accessKey, String secretKey) {
}
