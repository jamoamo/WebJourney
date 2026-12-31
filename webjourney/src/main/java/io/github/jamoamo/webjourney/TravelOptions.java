/*
 * The MIT License
 *
 * Copyright 2023 James Amoore.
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
package io.github.jamoamo.webjourney;

import io.github.jamoamo.webjourney.api.IJourneyObserver;
import io.github.jamoamo.webjourney.api.entity.IEntityCache;
import io.github.jamoamo.webjourney.api.entity.InMemoryEntityCache;
import io.github.jamoamo.webjourney.api.ITravelOptions;
import io.github.jamoamo.webjourney.api.IRetryPolicy;
import io.github.jamoamo.webjourney.api.IJourneyPassenger;
import io.github.jamoamo.webjourney.api.web.IPreferredBrowserStrategy;
import io.github.jamoamo.webjourney.api.web.PreferredBrowserStrategy;
import io.github.jamoamo.webjourney.reserved.selenium.ChromeBrowserFactory;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A set of options for travelling a web journey.
 * @author James Amoore
 */
public final class TravelOptions implements ITravelOptions
{
	private IPreferredBrowserStrategy preferredBrowserStrategy 
			  = new PreferredBrowserStrategy(new ChromeBrowserFactory());
	
	private List<IJourneyObserver> journeyObservers = new ArrayList<>();

	private List<IJourneyPassenger> journeyPassengers = new ArrayList<>();

	private IRetryPolicy retryPolicy = io.github.jamoamo.webjourney.api.RetryPolicyBuilder.builder().build();

	private static final Duration DEFAULT_ELEMENT_WAIT_TIMEOUT = Duration.ofSeconds(10);

	private Duration elementWaitTimeout = DEFAULT_ELEMENT_WAIT_TIMEOUT;

	private Duration optionalElementWaitTimeout = DEFAULT_ELEMENT_WAIT_TIMEOUT;

	private static final String DEFAULT_SCREENSHOT_DIRECTORY = "output/screenshot";

	private boolean screenshotOnNavigationEnabled = false;

	private String screenshotDirectory = DEFAULT_SCREENSHOT_DIRECTORY;

	private IEntityCache entityCache = DefaultEntityCacheHolder.INSTANCE;

	private boolean entityCacheEnabled = true;

	/**
	 * Lazily creates the process-wide default cache shared by all options that do not set their own, preserving
	 * the previous behaviour of a cache that outlives individual journeys.
	 */
	private static final class DefaultEntityCacheHolder
	{
		private static final IEntityCache INSTANCE = new InMemoryEntityCache();
	}


	/**
	 * Sets the preferred browser strategy to use. 
	 * @param strategy the strategy to use to create the preferred browser.
	 */
	@Override
	public void setPreferredBrowserStrategy(IPreferredBrowserStrategy strategy)
	{
		this.preferredBrowserStrategy = strategy;
	}
	
	/**
	 * Returns the preferred browser strategy.
	 * @return the preferred browser strategy.
	 */
	@Override
	public IPreferredBrowserStrategy getPreferredBrowserStrategy()
	{
		return this.preferredBrowserStrategy;
	}

	/**
	 * Adds an observer to the journey.
	 * @param observer the observer to add.
	 */
	@Override
	public void addObserver(IJourneyObserver observer)
	{
		this.journeyObservers.add(observer);
	}

	/**
	 * Retrieves the journey observers.
	 * @return the journey observers
	 */
	@Override
	public List<IJourneyObserver> getJourneyObservers()
	{
		return Collections.unmodifiableList(this.journeyObservers);
	}
	
	/**
	 * Adds a passenger to the journey.
	 * @param passenger the passenger to add.
	 */
	@Override
	public void addPassenger(IJourneyPassenger passenger)
	{
		this.journeyPassengers.add(passenger);
	}

	/**
	 * Retrieves the journey passengers.
	 * @return the journey passengers
	 */
	@Override
	public List<IJourneyPassenger> getJourneyPassengers()
	{
		return Collections.unmodifiableList(this.journeyPassengers);
	}

	@Override
	public IRetryPolicy getRetryPolicy()
	{
		return this.retryPolicy;
	}

	@Override
	public void setRetryPolicy(IRetryPolicy retryPolicy)
	{
		this.retryPolicy = retryPolicy;
	}

	@Override
	public Duration getElementWaitTimeout()
	{
		return zeroIfUnset(this.elementWaitTimeout);
	}

	@Override
	public void setElementWaitTimeout(Duration timeout)
	{
		this.elementWaitTimeout = timeout;
	}

	@Override
	public Duration getOptionalElementWaitTimeout()
	{
		return zeroIfUnset(this.optionalElementWaitTimeout);
	}

	@Override
	public void setOptionalElementWaitTimeout(Duration timeout)
	{
		this.optionalElementWaitTimeout = timeout;
	}

	private static Duration zeroIfUnset(Duration timeout)
	{
		return timeout == null || timeout.isNegative() ? Duration.ZERO : timeout;
	}

	@Override
	public boolean isScreenshotOnNavigationEnabled()
	{
		return this.screenshotOnNavigationEnabled;
	}

	@Override
	public void setScreenshotOnNavigationEnabled(boolean enabled)
	{
		this.screenshotOnNavigationEnabled = enabled;
	}

	@Override
	public String getScreenshotDirectory()
	{
		return this.screenshotDirectory;
	}

	@Override
	public void setScreenshotDirectory(String directory)
	{
		this.screenshotDirectory = (directory == null || directory.isBlank())
			? DEFAULT_SCREENSHOT_DIRECTORY : directory;
	}

	@Override
	public IEntityCache getEntityCache()
	{
		return this.entityCache;
	}

	@Override
	public void setEntityCache(IEntityCache entityCache)
	{
		this.entityCache = entityCache == null ? DefaultEntityCacheHolder.INSTANCE : entityCache;
	}

	@Override
	public boolean isEntityCacheEnabled()
	{
		return this.entityCacheEnabled;
	}

	@Override
	public void setEntityCacheEnabled(boolean enabled)
	{
		this.entityCacheEnabled = enabled;
	}
}
