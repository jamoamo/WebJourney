/*
 * The MIT License
 *
 * Copyright 2024 James Amoore.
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
package io.github.jamoamo.webjourney.api;

import io.github.jamoamo.webjourney.api.entity.IEntityCache;
import io.github.jamoamo.webjourney.api.web.IPreferredBrowserStrategy;
import java.time.Duration;
import java.util.List;

/**
 *
 * @author James Amoore
 */
public interface ITravelOptions
{
	/**
	 * Sets the preferred browser strategy to use.
	 * @param strategy the strategy to use to create the preferred browser.
	 */
	void setPreferredBrowserStrategy(IPreferredBrowserStrategy strategy);

	/**
	 * Returns the preferred browser strategy.
	 * @return the preferred browser strategy.
	 */
	IPreferredBrowserStrategy getPreferredBrowserStrategy();
	
	/**
	 * Adds an observer to the journey.
	 * @param observer the observer to add.
	 */
	void addObserver(IJourneyObserver observer);

	/**
	 * Retrieves the journey observers.
	 * @return the journey observers
	 */
	List<IJourneyObserver> getJourneyObservers();

	/**
	 * Adds a passenger to the journey.
	 * @param passenger the passenger to add.
	 */
	void addPassenger(IJourneyPassenger passenger);

	/**
	 * Retrieves the journey passengers.
	 * @return the journey passengers
	 */
	List<IJourneyPassenger> getJourneyPassengers();
	
	/**
	 * Retrieves the retry policy for operations that can be retried.
	 * @return the retry policy
	 */
	IRetryPolicy getRetryPolicy();

	/**
	 * Sets the retry policy for operations that can be retried.
	 * @param retryPolicy the retry policy to use
	 */
	void setRetryPolicy(IRetryPolicy retryPolicy);

	/**
	 * Retrieves the default maximum time to wait for an element to be present when reading it.
	 * <p>
	 * This default applies to reads of a single, required element that do not specify their own wait. A
	 * {@link Duration#isZero() zero} duration disables waiting. It is also how long an element is looked for while its
	 * page is still loading, however short the element's own wait.
	 * @return the default element wait timeout. Never returns a negative duration.
	 */
	Duration getElementWaitTimeout();

	/**
	 * Sets the default maximum time to wait for an element to be present when reading it.
	 * @param timeout the default element wait timeout. A {@code null} or zero duration disables waiting.
	 */
	void setElementWaitTimeout(Duration timeout);

	/**
	 * Retrieves the default maximum time to wait for elements that a page may properly be without: optional elements,
	 * the elements conditions are evaluated on, and lists of elements, where it is the wait for the first item.
	 * <p>
	 * This default applies to reads that do not specify their own wait. A {@link Duration#isZero() zero} duration
	 * disables waiting, which suits pages whose elements are all present once loaded. Such an element is still only
	 * taken to be absent once its page has loaded, or {@link #getElementWaitTimeout()} has passed.
	 * <p>
	 * An implementation without this option uses its {@link #getElementWaitTimeout() element wait} here too.
	 * @return the default wait timeout for optional elements and lists. Never returns a negative duration.
	 */
	default Duration getOptionalElementWaitTimeout()
	{
		return getElementWaitTimeout();
	}

	/**
	 * Sets the default maximum time to wait for optional elements and lists of elements.
	 * @param timeout the default wait timeout. A {@code null} or zero duration disables waiting.
	 * @throws UnsupportedOperationException if the implementation does not have this option.
	 * @see #getOptionalElementWaitTimeout()
	 */
	default void setOptionalElementWaitTimeout(Duration timeout)
	{
		throw new UnsupportedOperationException("These travel options have no wait for optional elements");
	}

	/**
	 * Whether a screenshot should be captured after each navigation (to a URL, back, or forward).
	 * Intended for debugging journeys where the page content cannot otherwise be inspected -- e.g. a
	 * remote/headless browser. Disabled by default, since it costs a screenshot round-trip per navigation.
	 * @return true if screenshots should be captured on navigation.
	 */
	boolean isScreenshotOnNavigationEnabled();

	/**
	 * Sets whether a screenshot should be captured after each navigation.
	 * @param enabled true to capture a screenshot after each navigation.
	 */
	void setScreenshotOnNavigationEnabled(boolean enabled);

	/**
	 * The directory screenshots are written to when
	 * {@link #isScreenshotOnNavigationEnabled() navigation screenshots} are enabled.
	 * @return the screenshot directory. Never null.
	 */
	String getScreenshotDirectory();

	/**
	 * Sets the directory screenshots are written to.
	 * @param directory the screenshot directory. A {@code null} or blank value resets it to the default.
	 */
	void setScreenshotDirectory(String directory);

	/**
	 * Retrieves the cache used for entities extracted from a URL. The cache is consulted before navigating to
	 * the URL, so a hit skips the page visit.
	 * @return the entity cache. Never null.
	 */
	IEntityCache getEntityCache();

	/**
	 * Sets the cache used for entities extracted from a URL (for example a persistent implementation).
	 * @param entityCache the entity cache. A {@code null} value resets it to the default in-memory cache.
	 */
	void setEntityCache(IEntityCache entityCache);

	/**
	 * Whether the entity cache is used at all. Enabled by default.
	 * @return true if the entity cache is enabled.
	 */
	boolean isEntityCacheEnabled();

	/**
	 * Sets whether the entity cache is used. When disabled, every entity is scraped from its page.
	 * @param enabled true to use the entity cache.
	 */
	void setEntityCacheEnabled(boolean enabled);
}
