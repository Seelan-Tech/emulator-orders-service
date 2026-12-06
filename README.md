# Emulator orders service

A small Spring Boot service that shows how to **integration-test against a real AWS Emulator with Testcontainers**, and
how to **watch that test emulator in [Emulator Console](https://github.com/Seelan-Tech/emulator-console)** while the
test or the app runs. The console is optional; everything else needs only Docker. Not affiliated with AWS.

It is a demo, not a template to ship: the service is deliberately tiny so the testing setup is the thing to read.

## What it shows

- **A throwaway emulator per test run.** [`EmulatorConfig`](src/test/java/com/seelantech/orders/EmulatorConfig.java)
  starts an `EmulatorContainer` from
  [`com.seelantech:testcontainers-emulator`](https://github.com/Seelan-Tech/testcontainers-emulator) as a Spring bean.
  It hands the service this run's endpoint, credentials and TLS certificate, and creates the bucket and queue.
- **No changes to the service for tests.** The production code in `src/main` only reads `app.aws.*` settings. The one
  hook for tests is an optional `TlsTrustManagersProvider` in
  [`AwsConfig`](src/main/java/com/seelantech/orders/AwsConfig.java), because the emulator's certificate is new on every
  start and signed by nobody. Nothing skips certificate checks.
- **Real clients, real behaviour.** The tests call the HTTP API and read back from S3 and SQS through the AWS SDK. Nothing
  is mocked.
- **Seeing what the test did.** Set one variable and the test emulator appears in Emulator Console, where you can browse
  the bucket, the queue and the message flow while a breakpoint holds the test.

## The service

| Request | Does |
|---|---|
| `POST /orders` with `{"item":"widget","quantity":3}` | Stores the order in the `orders` S3 bucket and announces its id on the `order-events` SQS queue. Answers `201` with the order. |
| `GET /orders/{id}` | Reads the order back from S3. Answers `404` for an unknown id. |

## Run the tests

You need **Docker** and **JDK 21** (Gradle finds it through its toolchain support).

```sh
./gradlew test
```

The first run builds the emulator image from AWS's signed package, which is a download of over 200 MB. Later runs reuse
Docker's cache.

## Run the app against a test emulator

```sh
./gradlew bootTestRun
```

This starts the service on port 8080 with a fresh emulator, using the same configuration as the tests.

```sh
curl -X POST localhost:8080/orders -H 'content-type: application/json' -d '{"item":"widget","quantity":3}'
curl localhost:8080/orders/<id from the answer>
```

Stop it with Ctrl+C. The emulator goes with it, so every run starts empty.

## Watch it in Emulator Console (optional)

Everything above works without the console. Add it when you want to see what a test did: browse the bucket, the queue
and the message flow while a breakpoint holds the test.

Start a console. [`compose.yaml`](compose.yaml) runs just the console, with no emulator, because the tests start their own:

```sh
docker compose up -d      # http://127.0.0.1:3000, or CONSOLE_PORT=3100 docker compose up -d
```

Then tell the service where it is. The same variable works for the app and for the tests:

```sh
EMULATOR_CONSOLE_URL=http://127.0.0.1:3000 ./gradlew bootTestRun
EMULATOR_CONSOLE_URL=http://127.0.0.1:3000 ./gradlew test
```

Open <http://127.0.0.1:3000>. A target named `Test emulator <container id>` appears, with this run's credentials and
certificate already filled in, and disappears when the emulator stops.

The screenshots below were taken while `bootTestRun` was running and three orders had been posted. The bucket holds the
three orders the service stored, and the queue holds the three announcements it sent.

![The orders bucket in Emulator Console, showing three order objects](docs/images/console-s3-orders.png)

![The order-events queue in Emulator Console, showing three available messages](docs/images/console-sqs-order-events.png)
 To inspect a test, set the variable in your IDE's
run configuration and put a breakpoint after the call you want to look at. Stop the console with `docker compose down`.

Already running Emulator Console some other way? Point `EMULATOR_CONSOLE_URL` at it instead and skip `compose.yaml`; the
test emulator is added beside your own targets. The [console's repository](https://github.com/Seelan-Tech/emulator-console)
has its full stack, with a long-lived emulator, and its documentation.

Only a console on `localhost` is accepted, and if none answers the test carries on and logs a warning.

## Layout

| Path | What it is |
|---|---|
| `src/main/java/com/seelantech/orders/` | The service: controller, order record and AWS client setup |
| `src/test/java/com/seelantech/orders/EmulatorConfig.java` | The Testcontainers setup, which is the part to copy |
| `src/test/java/com/seelantech/orders/OrdersApiTest.java` | End-to-end tests through HTTP, S3 and SQS |
| `src/test/java/com/seelantech/orders/TestOrdersApplication.java` | Entry point behind `bootTestRun` |
| `compose.yaml` | Optional: Emulator Console on its own |
| `docs/images/` | Screenshots used by this README |

## Versions

Spring Boot 4.2, AWS SDK for Java 2.60, Gradle 9.9, and `testcontainers-emulator` 0.1.0 from Maven Central.
Continuous integration runs `./gradlew build` on every pull request.

## Limitations

- The emulator builds from the AWS Emulator's own package, which is downloaded when the image is built and never stored
  in this repository.
- Only S3 and SQS are used here. The emulator and the console cover many more services.
- Other containers cannot call the emulator by network name, because its certificate only names `localhost`, `127.0.0.1`
  and `::1`. See the library's README for details.

## License

[MIT](LICENSE), copyright Seelan Technologies LLC. This is a demo. The AWS Emulator and Emulator Console are separate
projects with their own licenses; this repository does not contain them. Not affiliated with AWS.
