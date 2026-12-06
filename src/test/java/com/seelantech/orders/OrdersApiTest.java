package com.seelantech.orders;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(EmulatorConfig.class)
class OrdersApiTest {

    @Value("${local.server.port}")
    int port;

    @Autowired
    SqsClient sqs;

    @Autowired
    JsonMapper json;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void storesAnOrderAndAnnouncesIt() throws Exception {
        HttpResponse<String> created = send(request("/orders")
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"item\":\"widget\",\"quantity\":3}")));
        assertThat(created.statusCode()).isEqualTo(201);
        Order order = json.readValue(created.body(), Order.class);

        HttpResponse<String> found = send(request("/orders/" + order.id()));
        assertThat(found.statusCode()).isEqualTo(200);
        assertThat(json.readValue(found.body(), Order.class)).isEqualTo(new Order(order.id(), "widget", 3));

        String queueUrl = sqs.getQueueUrl(r -> r.queueName("order-events")).queueUrl();
        assertThat(sqs.receiveMessage(r -> r.queueUrl(queueUrl).waitTimeSeconds(5)).messages())
                .extracting(m -> m.body())
                .containsExactly(order.id());
    }

    @Test
    void answersNotFoundForAnUnknownOrder() throws Exception {
        assertThat(send(request("/orders/nope")).statusCode()).isEqualTo(404);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
