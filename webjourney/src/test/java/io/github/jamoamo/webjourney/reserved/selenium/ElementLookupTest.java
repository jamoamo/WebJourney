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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebDriver;

@Timeout(10)
class ElementLookupTest
{
	private static final By BY = By.xpath("//p");
	private static final Duration LONG = Duration.ofMinutes(1);

	private final RemoteWebDriver driver = mock(RemoteWebDriver.class);
	private final WebElement element = mock(WebElement.class);
	private final ElementLookup lookup = new ElementLookup(this.driver, LONG);

	private void readyState(Object first, Object... rest)
	{
		when(this.driver.executeScript(anyString())).thenReturn(first, rest);
	}

	@Test
	void presentElement_isReturnedWithoutCheckingThePage()
	{
		when(this.driver.findElement(BY)).thenReturn(this.element);

		assertSame(this.element, this.lookup.find(this.driver, BY, Duration.ZERO));
		verify(this.driver, never()).executeScript(anyString());
	}

	@Test
	void absentElement_withoutWait_onALoadedPage_isGivenUpAtOnce()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent"));
		readyState("complete");

		assertNull(this.lookup.find(this.driver, BY, Duration.ZERO));
		verify(this.driver, times(2)).findElement(BY);
		verify(this.driver, times(1)).executeScript(anyString());
	}

	@Test
	void absentList_withoutWait_onALoadedPage_isEmptyAtOnce()
	{
		when(this.driver.findElements(BY)).thenReturn(List.of());
		readyState("complete");

		assertEquals(List.of(), this.lookup.findAll(this.driver, BY, Duration.ZERO));
		verify(this.driver, times(2)).findElements(BY);
	}

	@Test
	void list_withoutWait_isLookedForUntilThePageHasLoaded()
	{
		when(this.driver.findElements(BY)).thenReturn(List.of(), List.of(), List.of(this.element));
		readyState("loading", "interactive");

		assertEquals(List.of(this.element), this.lookup.findAll(this.driver, BY, Duration.ZERO));
	}

	@Test
	void elementThatArrivesJustBeforeThePageFinishes_isFound()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent")).thenReturn(this.element);
		readyState("complete");

		assertSame(this.element, this.lookup.find(this.driver, BY, Duration.ZERO));
	}

	@Test
	void pageThatNeverFinishesLoading_isGivenUpAfterTheLoadTimeout()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent"));
		readyState("interactive");
		long start = System.nanoTime();

		assertNull(new ElementLookup(this.driver, Duration.ofMillis(500)).find(this.driver, BY, Duration.ZERO));

		assertTrue(System.nanoTime() - start >= Duration.ofMillis(500).toNanos());
	}

	@Test
	void nullLoadTimeout_doesNotWaitForThePageToLoad()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent"));

		assertNull(new ElementLookup(this.driver, null).find(this.driver, BY, Duration.ZERO));
		verify(this.driver, never()).executeScript(anyString());
	}

	@Test
	void pageReplacedDuringTheCheck_isTakenAsStillLoading()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent")).thenReturn(this.element);
		when(this.driver.executeScript(anyString())).thenThrow(new JavascriptException("page went away"));

		assertSame(this.element, this.lookup.find(this.driver, BY, Duration.ZERO));
	}

	@Test
	void closedBrowser_isReportedRatherThanReadAsAnAbsentElement()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent"))
			.thenThrow(new NoSuchSessionException("gone"));
		when(this.driver.executeScript(anyString())).thenThrow(new NoSuchSessionException("gone"));

		assertThrows(NoSuchSessionException.class, () -> this.lookup.find(this.driver, BY, Duration.ZERO));
	}

	@Test
	void wait_isAppliedOnALoadedPage()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent"))
			.thenThrow(new NoSuchElementException("absent"))
			.thenReturn(this.element);
		readyState("complete");

		assertSame(this.element, this.lookup.find(this.driver, BY, LONG));
	}

	@Test
	void interruptedWait_failsAndKeepsTheInterrupt()
	{
		when(this.driver.findElement(BY)).thenThrow(new NoSuchElementException("absent"));
		Thread.currentThread().interrupt();

		assertThrows(WebDriverException.class, () -> this.lookup.find(this.driver, BY, LONG));
		assertTrue(Thread.interrupted());
	}
}
