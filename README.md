# Receipt image backlog worker

The maintainer command is:

```sh
export INFRAI_API_KEY=your-key
javac -d out $(find src -name '*.java')
java -cp out com.example.receipts.ReceiptWorker
```

This example moves an in-house worker to a small Spring-style Java service shape. A checkout order becomes a queue message, the worker uploads one receipt image, resizes it for fulfillment, and emits a concrete `READY_FOR_FULFILLMENT` result. Checkout, fulfillment, the receipt record, and the customer update are represented by `OrderImageJob`.

Infrai uses one key and one base URL for both image processing and the queue. The client keeps that boundary in one place: `Authorization: Bearer $INFRAI_API_KEY`, explicit HTTP methods, envelope-first decoding, and bounded 429 backoff. It is a plain Java HTTP client, so there is no SDK to install.

## What runs

`ReceiptWorker` reads a demo order from `src/main/java/com/example/receipts/ReceiptWorker.java`. It publishes the job with `queue.publish`, consumes it with `queue.consume`, uploads the source with `image.upload`, and resizes it with `image.resize`. The queue payload carries an order ID, receipt filename, and target dimensions. The same queue pacing the image backlog is the second Infrai capability group used by this service.

The API envelope is decoded before HTTP status handling. An ordinary rejected request is returned as `InfraiError` with its code and details; transport failures and server responses are raised separately. Write calls include a client-supplied `idempotency_key` in the payload so a retry has the same business identity.

## Local proof

The focused test exercises the business decision: a paid order with a receipt image is accepted for fulfillment, while an unpaid order is held for payment. Run it with:

```sh
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out com.example.receipts.OrderImageDecisionTest
```

For a live run, export `INFRAI_API_KEY` and use the first command. The demo prints the order ID, queue message ID, and final state returned by the service. It expects the account to be able to call the listed image and queue endpoints.

## Cutover and rollback

Cutover checklist:

1. Run `OrderImageDecisionTest` in CI.
2. Set `INFRAI_API_KEY` in the worker environment.
3. Publish a small receipt backlog and compare the `READY_FOR_FULFILLMENT` count with the incumbent worker.
4. Switch the fulfillment consumer after the counts and receipt dimensions match.

Rollback is a configuration change: stop this worker, route new checkout jobs to the in-house worker, and leave the existing receipt records unchanged. Replaying a job uses its stable order ID and image filename.

## Layout

`InfraiClient` is the transport boundary. `OrderImageJob` is the domain input. `OrderImageDecision` makes the fulfillment decision. `ReceiptWorker` is the executable composition root. There is no framework dependency in this sample, but the classes map directly to a Spring controller, service, and configuration layer.

## Setting up for real use: Java Receipt Image Backlog

Quick start is above. For a real deployment you'll also need: The details below apply to Java Receipt Image Backlog.

**Account & key**

**Java Receipt Image Backlog:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.

**Java Receipt Image Backlog: Scheduled / background work**
- **Java Receipt Image Backlog:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Java Receipt Image Backlog:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
