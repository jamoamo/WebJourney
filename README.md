![webjourney maven](https://img.shields.io/maven-central/v/io.github.jamoamo/webjourney)Includes a test utility (WIP) to test web interactions without a real browser/web page.![webjourney-test maven](https://img.shields.io/maven-central/v/io.github.jamoamo/webjourney-test)
# Web Journey

## Overview
Java library for automating web interactions via the concept of a sequence of actions on the web, defined as a web journey. Define the Path and interactions and let it run.

Built on top of Selenium for interacting with web pages.
## [WIP] Test Utility

Includes a test utility (WIP) to test web interactions without a real browser/web page.
## Retries

WebJourney includes robust, customizable retry capabilities via `failsafe` to handle transient network errors during navigation or action execution.

**Global Retry Policy via Builder**
```java
IJourney journey = JourneyBuilder.builder()
    .options()
        .retryPolicy()
            .maxRetries(3)
            .delay(Duration.ofSeconds(1)) // Failsafe retry delay
            .build()
        .apply()
    .build();
```

**Operation-Specific Retry Annotations**
For finer control when extracting nested entities, apply the `@Retry` annotation to `@ExtractFromUrl` fields. This overrides the default policy just for that navigation action:
```java
public class MyEntity {
    @ExtractFromUrl
    @Retry(maxRetries = 5, delayMs = 2000)
    private NestedEntity details;
}
```

**Refused connections are not retried (since the next release)**
Retrying a refused connection will not fix it, and repeating it against a host that is actively refusing you (a rate limit or an IP block, say) only makes matters worse. So a retry policy built with `RetryPolicyBuilder` never retries a failure that is, or is caused by, a refused connection (see `ConnectionFailures.isConnectionRefused`): it fails on the first attempt, with no retry delay. A refusal is a `ConnectException` whose message contains "refused", or a Selenium `WebDriverException` (other than `UnhandledAlertException` and `JavascriptException`, whose text the page controls) whose message contains Chromium's `ERR_CONNECTION_REFUSED`; a connect timeout, unreachable host or reset connection is still retried. Add your own rules for other failures with `abortOn`, which can be called more than once, and use `clearAbortRules()` to opt out of the default:
```java
IRetryPolicy policy = RetryPolicyBuilder.builder()
    .maxRetries(3)
    .abortOn(failure -> failure instanceof MyFatalException) // in addition to refused connections
    .build();

IRetryPolicy retryEverything = RetryPolicyBuilder.builder()
    .clearAbortRules() // a refused connection is retried like any other failure
    .build();
```
`IJourneyObserver` is told about retries through `actionRetried` and `actionRetryAborted`; both are optional to implement.

## Best-Effort Journeys (since the next release)

`bestEffortJourney` always attempts a sub journey (logging in, say) but does not stop the journey if it fails: the failure is logged and swallowed. Give the step a name, and pass a listener, to find out how it ended and to decide what happens next:

```java
IJourney journey = JourneyBuilder.path()
    .bestEffortJourney("login", login -> login.navigateTo("https://example.com/login")/* ... */.build(),
        outcome -> {
            if (outcome.isSuccess()) {
                return BestEffortDecision.CONTINUE;
            }
            // the original exception; the refusal may be anywhere in its cause chain
            if (ConnectionFailures.isConnectionRefused(outcome.getFailure())) {
                backOff(); // e.g. count it, and wait before the next run
                return BestEffortDecision.ABORT;
            }
            return BestEffortDecision.CONTINUE;
        })
    .navigateTo("https://example.com/matches")
    .build();
```

The listener is given a `BestEffortOutcome`:
- `getName()`: the step's name (`"BestEffort"` when you don't give one).
- `isSuccess()` and `getFailure()`: `getFailure()` is non-null exactly when the sub journey failed. It is the original, unwrapped exception, so inspect its whole cause chain. It can reference the failed action and its inputs, so don't keep the outcome after the callback returns.
- `getElapsed()`: how long the sub journey took.
- `getRetryCount()`: how many times actions within the sub journey were retried.

The listener's `BestEffortDecision` says what to do next:
- `CONTINUE` carries on with the rest of the journey.
- `ABORT` after a failure stops the journey by rethrowing the original failure, cause chain intact. The step is not retried, whatever the retry policy, so the sub journey (and a login) is not run again. `ABORT` after a success is ignored.
- A listener that throws an `Exception` (checked or not) is logged at `ERROR` and treated as `CONTINUE`; an `Error` propagates. Returning `null` is also treated as `CONTINUE`.
- The failure can reference the failed action and its inputs, and its message can include text from the page, so treat it as untrusted and sensitive rather than passing it on unfiltered.

A refused connection fails on the first attempt (see Retries), so a caller that runs whole journeys in a loop should use the listener, and `ABORT`, to back off rather than rely on retries to slow it down. The overloads without a listener never abort the journey.

## Browser Cookies (since the next release)

`IBrowser` can read, add and delete cookies, so a login can be captured once and reused by a later browser instead of logging in every time:

```java
List<SessionCookie> getCookies() throws XWebException;
void addCookie(SessionCookie cookie) throws XWebException;
void deleteAllCookies() throws XWebException;
```

`SessionCookie` is an immutable value (`name`, `value`, `domain`, `path`, `expiry`, `secure`, `httpOnly`, `sameSite`); build one with `SessionCookie.builder(name, value, domain)`. A null expiry is a session cookie.

Rules to know:
- **Cookie values are credentials.** Never log them or put them in exception messages. `SessionCookie.toString()` omits the value, and the exceptions thrown by this API carry the cookie's name and domain only (the underlying Selenium exception is deliberately not chained, because its message can contain the value). If you persist cookies, protecting them is your job: `SessionCookie` is not `Serializable`.
- **Landing-page rule.** `getCookies()` only shows cookies for the current page's URL (HttpOnly cookies are included), and `addCookie` only works once the browser is on a page whose domain matches the cookie's domain. A domain-wide cookie (`.example.com`) can be added from any page on that domain, so land on a cheap page first, add the cookies, then navigate to where you need them.
- A browser may silently discard a cookie it considers invalid for the page rather than throw (Chrome does this for a Secure cookie added over plain http), so use `getCookies()` to confirm.
- Cookies must be read inside the journey: the browser is quit when the journey ends.
- Only Selenium-driven browsers support this; other `IBrowser` implementations throw `UnsupportedOperationException`. `MockBrowser` (webjourney-test) supports it and enforces the same domain rule.
- **Discovering support.** Call `browser.supportsCookies()` before using the cookie methods to check support without relying on catching `UnsupportedOperationException`; it returns `true` for Selenium-driven browsers and `MockBrowser`, and `false` (the default) for anything else.

Use it through `conditionalJourney`, whose condition function receives the live browser when it runs and whose branches are built lazily, so a cookie can be seeded and checked before deciding what to do next:

```java
FailableFunction<IBrowser, Boolean, JourneyException> seedAndCheck = browser -> {
    for (SessionCookie cookie : savedCookies) {
        browser.addCookie(cookie);
    }
    browser.getActiveWindow().navigateToUrl(new URL("https://example.com/members"));
    return !browser.getActiveWindow().getTitle().contains("Log in");
};
IJourney journey = JourneyBuilder.path()
    .navigateTo("https://example.com/")           // landing page on the cookie's domain
    .conditionalJourney(seedAndCheck,
        loggedIn -> loggedIn.navigateTo("https://example.com/data").build(),
        loggedOut -> login(loggedOut))             // fall back to a real login
    .build();
```

## Entity Cache (since the next release)

Entities extracted from a URL (`@ExtractFromUrl` and friends) are cached by entity class and *source* URL (fragment
dropped, scheme and host lower-cased). The cache is consulted **before** the browser navigates, so a hit skips the
page visit (and the navigate-back) entirely. Only fully scraped entities are stored.

The default cache is an in-memory, thread-safe `InMemoryEntityCache`, bounded by size (least recently used evicted
first) and time-to-live after write, defaulting to 10000 entries and 24 hours. Override with the system properties
`webjourney.entitycache.maxEntries` and `webjourney.entitycache.ttl` (ISO-8601, e.g. `PT12H`), or plug in your own
`IEntityCache` (for example a persistent one) via `ITravelOptions.setEntityCache(...)`. Implementations must be
thread-safe and return an independent instance from every `get`. Disable caching with
`ITravelOptions.setEntityCacheEnabled(false)`.

On a cache hit the journey passengers and creation listeners receive `entityCreationStarted` followed by
`entityCreated` with the copy, so they stay balanced. Concurrent first misses for the same URL may both scrape;
the last write wins.

## Text Node Extraction (since 0.8.0)

`@ExtractValue` resolves its XPath to an element. Some content, however, is a bare text node sitting
between sibling elements (for example a trailing line of text directly after a `</table>`), which cannot
be represented as a web element. `@ExtractTextValue` fills this gap: its `path` is expected to resolve
to one or more DOM text nodes (an XPath that resolves to elements instead simply matches nothing - it
does not fall back to returning element text).

```java
public class Over {
    @ExtractValue(path = "tbody/tr")
    private List<Row> rows;

    @ExtractTextValue(path = "following-sibling::text()[1]", optional = true)
    private String endOfOverLine;
}
```

Given `</table>\n    End of over 1: (4 runs scored) Sri Lanka 4-0\n<table>...`, `endOfOverLine` above is
`"End of over 1: (4 runs scored) Sri Lanka 4-0"` - the surrounding whitespace/newlines that real HTML
formatting puts around a text node are stripped, because extracted values are trimmed by default
(`trim = true`). Set `trim = false` to get the raw, untrimmed text node value instead.

Bind to a `String` to capture the first matching text node, or to a `List<String>` to capture every
matching text node in document order. As with `@ExtractValue`, `optional = true` means extraction
resolves to `null` (or an empty list) rather than throwing when nothing matches.

To extract a sub-string of a text node (for example just `"4"` out of
`"End of over 1: (4 runs scored) Sri Lanka 4-0"`), compose with `@RegexExtractValue` via its
`extractTextValue` attribute, as an alternative to `extractValue`:

```java
@RegexExtractValue(
    extractTextValue = @ExtractTextValue(path = "following-sibling::text()[1]"),
    regexes = {".*\\((?<runs>\\d+) runs scored\\).*"},
    groupName = "runs")
private String runsScoredThisOver;
```

Exactly one of `extractValue`/`extractTextValue` must be set on a `@RegexExtractValue`. This composition
is not (yet) available on `@ConditionalExtractValue`/`@ConditionalExtractFromUrl` - those still only
accept `@ExtractValue` as their `if`/`then` source. Generalizing them the same way is a larger, separate
change (every `if`/`then` attribute would need a text-node counterpart); raise it if you need it.

Note: text node extraction requires a parent element context - it is only supported on fields of an
entity that is itself extracted from a repeated or nested element (as `Over` is above), not on the root
entity read directly from the page (e.g. the argument to `consumePage`, or an `@ExtractFromUrl` target).
Using `@ExtractTextValue` on such a page-level entity fails fast with a clear error as soon as that
entity is defined, rather than only when the field is actually scraped.

For offline testing, `webjourney-test`'s `MockElement` can represent text nodes via
`MockElement.textNode("some text")`, added as a child alongside ordinary element children. Its XPath
support is intentionally minimal - `text()` and `following-sibling::text()[n]` - and it throws
`UnsupportedOperationException` for anything else, rather than silently returning no match.
