# Report

## 1. Which defect did you find first, and which test exposed it? What was the fix?

The first defect was in OrderService.checkout: the quantity check was
quantity < 0, so a quantity of zero passed validation and the API answered
201 with a total of 0. The test quantityZeroIsRejected exposes it, because it
expects an IllegalArgumentException for quantity 0 and verifies that the
payment gateway is never called. The fix was changing the condition to
quantity <= 0.

The second defect was the discount boundary. The code used subtotal >= 100,
while the README says the discount applies only when the subtotal is greater
than 100. The test subtotalExactly100GetsNoDiscount (4 x 25 = 100, expected
total 100, not 90) exposes it. The fix was subtotal > 100.
The API test "quantity zero returns 400" covers the first defect at the HTTP
level as well.

## 2. Which level gave feedback fastest, and which was slowest?

Times from my GitHub Actions runs:

| Job | Green run | Red run |
| --- | --- | --- |
| unit-tests | 29s | 17s |
| api-tests | 27s | 22s (failed) |
| ui-tests | 53s | did not start |

Unit tests were the fastest: they need no server and no browser, and locally
they finish in a few seconds. UI tests were the slowest because the job
installs Chromium, starts the backend and drives a real browser.

## 3. Why do the UI tests run last, and what would happen if the order were reversed?

UI tests are the slowest and most expensive level, and they depend on the
backend logic being correct. When I deliberately changed POST /api/orders to
return 200 instead of 201, unit-tests passed, api-tests failed after 22s
and ui-tests never started (0s). So the pipeline stopped before wasting a
minute on a browser. If the order were reversed, every simple bug would only be
reported after the slowest job, the time to the first useful failure would grow
from seconds to about a minute or more, and runner minutes would be spent on
tests that cannot pass anyway.

## 4. What did I have to change so the tests could run on the pipeline?

- The backend is started in the background (nohup mvn spring-boot:run &) so
  that the following step can run while the app stays up.
- A curl loop waits until http://localhost:8080/ answers, because tests
  that start before Spring Boot is ready fail.
- The tests use baseURL from playwright.config.ts instead of a hard-coded
  address, so they behave the same locally and on the runner.
- The runner is clean, so each job installs Java 25 and Node itself, runs
  npm install in e2e/, and the UI job runs
  npx playwright install --with-deps chromium.
- The Playwright HTML report is uploaded as an artifact only when the UI job
  fails.

## 5. A test that was flaky or failed for a reason I did not expect

My first git push failed with
403 because Git used stored credentials of another GitHub account than the one
owning the repository, and I had also mistyped the remote name as orgin.
I fixed it by removing the stored credential in Windows Credential Manager and
re-adding the remote as origin.
I also noticed that retries: 1 in the Playwright config can hide flaky
tests, because a test that fails once and passes on retry is reported as passed.

## Evidence

- Red run (deliberate failure): <https://github.com/sak504853-ui/order-app/actions/runs/50396156437>
- Last green run: <https://github.com/sak504853-ui/order-app/actions/runs/50396660608>
- Merged pull request: <https://github.com/sak504853-ui/order-app/actions/runs/50395043789>