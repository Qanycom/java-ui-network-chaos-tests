# Java UI Network Chaos Tests

A Java AQA portfolio project that verifies browser behaviour when a checkout depends on an unstable external payment service.

The repository includes a small Spring Boot interface only as a deterministic system under test. The main value is in the UI automation design: each test controls the upstream service with WireMock, performs real browser actions with Selenide, and validates both what the user sees and what was actually sent over HTTP.

## What is tested

### 1. Safe retry after a temporary outage

The payment service returns `503` for the first request and succeeds on the retry.

The test verifies that:

- the interface explains that the operation can be retried
- the retry button becomes available
- the second request contains the exact same JSON payload
- the same `Idempotency-Key` is reused
- the successful confirmation is displayed

This catches a dangerous frontend defect where a retry silently creates a new operation instead of continuing the original one.

### 2. Two immediate clicks create one request

The payment service intentionally responds slowly while the test triggers two immediate clicks.

The test verifies that:

- the loader becomes visible
- the submit button is disabled while the request is pending
- only one request reaches the payment service
- the checkout finishes successfully

This validates the business side effect, not only the visual state of the button.

### 3. Refresh after an uncertain timeout

The payment service receives the request but responds later than the application timeout. The browser therefore cannot know whether the payment was completed.

The test then refreshes the page and verifies that:

- the email and selected plan are restored from session storage
- the unfinished checkout is detected
- retry remains available after refresh
- the original idempotency key is reused
- the retry body is identical to the timed-out request

This reproduces a realistic recovery case that basic happy-path UI tests usually miss.

## Stack

- Java 17
- Spring Boot 3
- JUnit Jupiter
- Selenide
- Selenium WebDriver
- WireMock
- AssertJ
- Allure
- Maven
- GitHub Actions

## Architecture

```text
Real browser
    |
    v
Spring Boot checkout UI
    |
    v
PaymentGatewayClient
    |
    v
WireMock payment service controlled by each test
```

The UI stores two separate browser states:

- a form draft
- an unfinished checkout containing the payload and idempotency key

A successful response clears both values. A failed or timed-out request keeps them so the same operation can be retried safely.

## Requirements

- JDK 17 or newer
- Maven 3.9+
- Google Chrome, Chromium, or another Chrome-compatible browser

Docker is not required.

## Run

Headless mode:

```bash
mvn clean test
```

Visible browser:

```bash
mvn clean test -Dselenide.headless=false
```

Custom Chromium path:

```bash
mvn clean test -Dselenide.browserBinary=/path/to/chromium
```

## Allure report

```bash
mvn allure:serve
```

Selenide also stores screenshots and page sources for failed tests in:

```text
target/selenide-reports
```

## Main files

```text
src/test/java/com/qanycom/networkchaos/NetworkChaosUiTest.java
src/test/java/com/qanycom/networkchaos/pages/CheckoutPage.java
src/main/resources/static/app.js
```

## Suggested GitHub repository description

> Java UI automation project testing safe retries, duplicate-submit prevention, timeout recovery, browser state restoration, and idempotency with Selenide and WireMock.

## Interview explanation

> I wanted to test more than whether a button opens the next page. I created a controlled payment dependency with WireMock and reproduced three network failure modes in a real browser. The assertions cover the UI state and the outgoing HTTP requests, including payload equality and idempotency-key reuse. This allows the tests to detect duplicate-payment risks that a normal visual UI check would miss.
