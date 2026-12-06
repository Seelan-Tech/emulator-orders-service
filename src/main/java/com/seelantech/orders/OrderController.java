package com.seelantech.orders;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping("/orders")
class OrderController {

    record NewOrder(String item, int quantity) {
    }

    private final S3Client s3;
    private final SqsClient sqs;
    private final JsonMapper json;
    private final String bucket;
    private final String queue;

    OrderController(S3Client s3, SqsClient sqs, JsonMapper json,
            @Value("${app.orders.bucket}") String bucket, @Value("${app.orders.queue}") String queue) {
        this.s3 = s3;
        this.sqs = sqs;
        this.json = json;
        this.bucket = bucket;
        this.queue = queue;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Order create(@RequestBody NewOrder request) {
        Order order = new Order(UUID.randomUUID().toString(), request.item(), request.quantity());
        s3.putObject(r -> r.bucket(bucket).key(order.id()),
                software.amazon.awssdk.core.sync.RequestBody.fromString(json.writeValueAsString(order)));
        String queueUrl = sqs.getQueueUrl(r -> r.queueName(queue)).queueUrl();
        sqs.sendMessage(r -> r.queueUrl(queueUrl).messageBody(order.id()));
        return order;
    }

    @GetMapping("/{id}")
    Order find(@PathVariable String id) {
        try {
            return json.readValue(s3.getObjectAsBytes(r -> r.bucket(bucket).key(id)).asUtf8String(), Order.class);
        } catch (NoSuchKeyException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
