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

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.SearchContext;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;

/**
 * Looks elements up, waiting for them where asked. This is the only place that waits: the driver's own implicit wait
 * must be zero, as it would otherwise be added to every lookup made here.
 *
 * <p>
 * An element is only reported absent once the wait has passed <em>and</em> the page has finished loading, so that a
 * lookup that does not wait cannot mistake a page that is still arriving for one without the element. A page that
 * does not finish loading is given up on after the load timeout.
 * </p>
 *
 * @author James Amoore
 */
final class ElementLookup
{
	/**
	 * The wait applied when a lookup does not say how long to wait.
	 */
	static final Duration DEFAULT_WAIT = Duration.ofSeconds(10);

	private static final Duration POLL_INTERVAL = Duration.ofMillis(200);
	private static final String READY_STATE_SCRIPT = "return document.readyState;";
	private static final String LOADED = "complete";

	private final WebDriver driver;
	private final Duration loadTimeout;

	ElementLookup(WebDriver driver)
	{
		this(driver, DEFAULT_WAIT);
	}

	/**
	 * Creates a new instance.
	 *
	 * @param driver      the driver, used to tell if the page has loaded. If it is {@code null}, or can't run
	 *                    scripts, the page is taken to have loaded.
	 * @param loadTimeout how long to keep looking for an element while the page is still loading; {@code null} is
	 *                    taken as zero
	 */
	ElementLookup(WebDriver driver, Duration loadTimeout)
	{
		this.driver = driver;
		this.loadTimeout = loadTimeout == null ? Duration.ZERO : loadTimeout;
	}

	/**
	 * Finds an element.
	 *
	 * @param context where to look
	 * @param by      what to look for
	 * @param wait    how long to wait for the element, or {@code null} for the default. Zero or less does not wait.
	 *
	 * @return the element, or {@code null} if it is absent
	 */
	WebElement find(SearchContext context, By by, Duration wait)
	{
		return poll(() ->
		{
			try
			{
				return context.findElement(by);
			}
			catch(NoSuchElementException ex)
			{
				return null;
			}
		}, wait);
	}

	/**
	 * Finds all matching elements, waiting for there to be at least one.
	 *
	 * @param context where to look
	 * @param by      what to look for
	 * @param wait    how long to wait for an element, or {@code null} for the default. Zero or less does not wait.
	 *
	 * @return the elements, empty if there are none
	 */
	List<WebElement> findAll(SearchContext context, By by, Duration wait)
	{
		List<WebElement> found = poll(() ->
		{
			List<WebElement> elements = context.findElements(by);
			return elements.isEmpty() ? null : elements;
		}, wait);
		return found == null ? List.of() : found;
	}

	private <T> T poll(Supplier<T> lookup, Duration requestedWait)
	{
		Duration wait = requestedWait == null ? DEFAULT_WAIT : requestedWait;
		long start = System.nanoTime();
		boolean loaded = false;
		while(true)
		{
			T found = lookup.get();
			if(found != null)
			{
				return found;
			}
			Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
			if(elapsed.compareTo(wait) >= 0)
			{
				if(loaded || elapsed.compareTo(this.loadTimeout) >= 0)
				{
					return null;
				}
				loaded = isPageLoaded();
				if(loaded)
				{
					// The element may have arrived between the lookup and the page finishing, so look once more.
					continue;
				}
			}
			pause();
		}
	}

	private boolean isPageLoaded()
	{
		if(!(this.driver instanceof JavascriptExecutor executor))
		{
			return true;
		}
		try
		{
			Object state = executor.executeScript(READY_STATE_SCRIPT);
			return state == null || LOADED.equals(state);
		}
		catch(WebDriverException ex)
		{
			// e.g. the page was replaced while the script ran. If the browser is gone, the next lookup says so.
			return false;
		}
	}

	private static void pause()
	{
		try
		{
			Thread.sleep(POLL_INTERVAL.toMillis());
		}
		catch(InterruptedException ex)
		{
			Thread.currentThread().interrupt();
			throw new WebDriverException("Interrupted while waiting for an element.", ex);
		}
	}
}
