name: UI network chaos tests

on:
  push:
    branches: [ main ]
  pull_request:
  workflow_dispatch:

jobs:
  test:
    runs-on: ubuntu-latest
    timeout-minutes: 15

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up Java 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
          cache: maven

      - name: Show browser version
        run: google-chrome --version

      - name: Run UI tests
        run: mvn --batch-mode --no-transfer-progress clean test -Dselenide.headless=true

      - name: Upload test evidence
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: ui-test-evidence
          path: |
            target/surefire-reports
            target/selenide-reports
            target/allure-results
          if-no-files-found: warn
