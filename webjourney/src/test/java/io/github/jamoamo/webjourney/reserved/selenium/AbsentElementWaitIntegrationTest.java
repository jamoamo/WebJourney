/*
 * The MIT License
 *
 * Copyright 2026 James Amoore.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package io.github.jamoamo.webjourney.reserved.selenium;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.jamoamo.webjourney.JourneyBuilder;
import io.github.jamoamo.webjourney.TravelOptions;
import io.github.jamoamo.webjourney.WebTraveller;
import io.github.jamoamo.webjourney.annotation.ExtractValue;
import io.github.jamoamo.webjourney.annotation.form.Button;
import io.github.jamoamo.webjourney.api.IJourney;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.openqa.selenium.By;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

/**
 * Real headless Chrome tests of how long absent elements are waited for, against a local server.
 */
@Timeout(60)
public class AbsentElementWaitIntegrationTest
{
	private static final String ROWS = "<table><tr><td class=\"first\">one</td></tr><tr><td class=\"second\">two</td></tr></table>";
	/** Far longer than the tests take, so that waiting for any one element shows. */
	private static final Duration LONG_WAIT = Duration.ofSeconds(20);

	private static HttpServer server;
	private static ExecutorService executor;
	/** When the last page was asked for, so that starting and closing Chrome are not timed. */
	private static volatile long requestedAt;
	private static volatile long consumedAt;

	@BeforeAll
	static void startServer() throws IOException
	{
		executor = Executors.newCachedThreadPool();
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.setExecutor(executor);
		server.createContext("/plain", x -> respond(x, 0, "<h1>title</h1><a href='/slow'>next</a>", ROWS));
		server.createContext("/slow", x -> respond(x, 1500, "<h1>title</h1>", ROWS));
		server.createContext("/endless", x -> respond(x, 20_000, "<h1>title</h1>", ROWS));
		server.createContext("/script", x -> respond(x, 0, "<h1>title</h1>",
			"<script>setTimeout(() => document.body.insertAdjacentHTML('beforeend', '" + ROWS + "'), 1500)</script>"));
		server.start();
	}

	@AfterAll
	static void stopServer()
	{
		server.stop(0);
		executor.shutdownNow();
	}

	/** Sends the start of the page, then the rest after a delay. */
	private static void respond(HttpExchange exchange, long delayMillis, String start, String rest) throws IOException
	{
		try(exchange)
		{
			requestedAt = System.nanoTime();
			exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
			exchange.sendResponseHeaders(200, 0);
			exchange.getResponseBody().write(("<html><body>" + start).getBytes(StandardCharsets.UTF_8));
			exchange.getResponseBody().flush();
			Thread.sleep(delayMillis);
			exchange.getResponseBody().write((rest + "</body></html>").getBytes(StandardCharsets.UTF_8));
		}
		catch(InterruptedException ex)
		{
			Thread.currentThread().interrupt();
		}
	}

	private static String url(String path)
	{
		return "http://localhost:" + server.getAddress().getPort() + path;
	}

	private static TravelOptions noWaitForOptionalElements()
	{
		TravelOptions options = new TravelOptions();
		options.setElementWaitTimeout(LONG_WAIT);
		options.setOptionalElementWaitTimeout(Duration.ZERO);
		return options;
	}

	private static <T> T consume(TravelOptions options, Class<T> type, String path)
	{
		AtomicReference<T> consumed = new AtomicReference<>();
		travel(options, JourneyBuilder.path().navigateTo(url(path)).consumePage(type, page ->
		{
			consumedAt = System.nanoTime();
			consumed.set(page);
		}).build());
		return consumed.get();
	}

	private static void assertNothingWaitedFor()
	{
		assertTrue(consumedAt - requestedAt < LONG_WAIT.toNanos(), "waited for an absent element");
	}

	private static void travel(TravelOptions options, IJourney journey)
	{
		new WebTraveller(options).travelJourney(journey);
	}

	@Test
	void absentOptionalElementsAndLists_areNotWaitedFor()
	{
		Sparse page = consume(noWaitForOptionalElements(), Sparse.class, "/plain");

		assertNothingWaitedFor();
		assertEquals("title", page.getTitle());
		assertNull(page.getAbsent());
		assertEquals(List.of(), page.getAbsentList());
		assertEquals(List.of(), page.getAbsentLinks());
		assertEquals(2, page.getRows().size());
		assertNull(page.getRows().get(0).getAbsent());
		assertEquals(List.of(), page.getRows().get(0).getAbsentList());
		assertEquals(List.of(), page.getRows().get(0).getAbsentLinks());
		assertEquals(List.of("first"), page.getRows().get(0).getCellClasses());
		assertEquals(List.of("second"), page.getRows().get(1).getCellClasses());
	}

	@Test
	void listOnASlowPageReachedByAClick_isReadInFull()
	{
		AtomicReference<Rows> consumed = new AtomicReference<>();

		travel(noWaitForOptionalElements(), JourneyBuilder.path()
			.navigateTo(url("/plain"))
			.clickButton(new LinkPage(), "next")
			.consumePage(Rows.class, consumed::set)
			.build());

		assertEquals(List.of("one", "two"), consumed.get().getRows());
	}

	@Test
	void listAddedByAScript_isWaitedForByDefault()
	{
		assertEquals(List.of("one", "two"), consume(new TravelOptions(), Rows.class, "/script").getRows());
	}

	@Test
	void waitOnAListField_overridesTheOption()
	{
		assertEquals(List.of("one", "two"),
			consume(noWaitForOptionalElements(), PatientRows.class, "/script").getRows());
	}

	@Test
	void noWaitOnAnOptionalField_overridesTheOption()
	{
		TravelOptions options = noWaitForOptionalElements();
		options.setOptionalElementWaitTimeout(LONG_WAIT);
		assertNull(consume(options, Impatient.class, "/plain").getAbsent());

		assertNothingWaitedFor();
	}

	/** The driver is told not to wait for pages to load, so the lookups start on a page that is still arriving. */
	@Test
	void pageStillLoading_isNotReadAsHavingNoRows()
	{
		ChromeDriver driver = impatientDriver();
		try
		{
			ElementLookup lookup = new ElementLookup(driver, LONG_WAIT);
			driver.manage().timeouts().implicitlyWait(Duration.ZERO);
			driver.get(url("/slow"));
			lookup.find(driver, By.xpath("//h1"), LONG_WAIT);
			assertEquals(0, driver.findElements(By.xpath("//td")).size(), "the page had already loaded");

			assertEquals(2, lookup.findAll(driver, By.xpath("//td"), Duration.ZERO).size());
		}
		finally
		{
			driver.quit();
		}
	}

	@Test
	void pageThatNeverFinishesLoading_isGivenUpOn()
	{
		ChromeDriver driver = impatientDriver();
		try
		{
			ElementLookup lookup = new ElementLookup(driver, Duration.ofSeconds(1));
			driver.manage().timeouts().implicitlyWait(Duration.ZERO);
			driver.get(url("/endless"));

			assertEquals(0, lookup.findAll(driver, By.xpath("//td"), Duration.ZERO).size());
		}
		finally
		{
			driver.quit();
		}
	}

	private static ChromeDriver impatientDriver()
	{
		ChromeOptions options = new ChromeOptions().addArguments("--headless=new", "--no-sandbox");
		options.setPageLoadStrategy(PageLoadStrategy.NONE);
		return new ChromeDriver(options);
	}

	public static class LinkPage
	{
		@Button(xPath = "//a")
		private Object next;
	}

	@lombok.Data
	public static class Rows
	{
		@ExtractValue(path = "//td")
		private List<String> rows;
	}

	@lombok.Data
	public static class PatientRows
	{
		@ExtractValue(path = "//td", waitSeconds = 10)
		private List<String> rows;
	}

	@lombok.Data
	public static class Impatient
	{
		@ExtractValue(path = "//b", optional = true, waitSeconds = 0)
		private String absent;
	}

	@lombok.Data
	public static class Sparse
	{
		@ExtractValue(path = "//h1")
		private String title;
		@ExtractValue(path = "//b", optional = true)
		private String absent;
		@ExtractValue(path = "//b")
		private List<String> absentList;
		@ExtractValue(path = "//b", attribute = "href")
		private List<String> absentLinks;
		@ExtractValue(path = "//tr")
		private List<Row> rows;
	}

	@lombok.Data
	public static class Row
	{
		@ExtractValue(path = "b", optional = true)
		private String absent;
		@ExtractValue(path = "b")
		private List<String> absentList;
		@ExtractValue(path = "b", attribute = "href")
		private List<String> absentLinks;
		@ExtractValue(path = "td", attribute = "class")
		private List<String> cellClasses;
	}
}
