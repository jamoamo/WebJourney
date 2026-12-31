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
package io.github.jamoamo.webjourney.reserved.selenium;

import io.github.jamoamo.webjourney.api.ITravelOptions;
import io.github.jamoamo.webjourney.api.web.IBrowser;
import io.github.jamoamo.webjourney.api.web.IBrowserWindow;
import io.github.jamoamo.webjourney.api.web.SessionCookie;
import io.github.jamoamo.webjourney.api.web.XWebException;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A browser that uses Selenium to drive the browser interactions.
 *
 * @author James Amoore
 */
class SeleniumDrivenBrowser implements IBrowser
{
	
	private static final Logger LOGGER = LoggerFactory.getLogger(SeleniumDrivenBrowser.class);

	private final RemoteWebDriver driver;
	private final SeleniumWindowManager windowManager;
	
	private final String browserName;
	private final String browserVersion;

	SeleniumDrivenBrowser(RemoteWebDriver driver)
	{
		this(driver, null);
	}

	/**
	 * Creates a new instance.
	 *
	 * @param driver        the driver
	 * @param travelOptions the options of the journey the browser is for, or {@code null} for the defaults
	 */
	SeleniumDrivenBrowser(RemoteWebDriver driver, ITravelOptions travelOptions)
	{
		this.driver = driver;
		if(travelOptions == null)
		{
			this.windowManager = new SeleniumWindowManager(this.driver);
		}
		else
		{
			this.windowManager = new SeleniumWindowManager(this.driver, travelOptions.isScreenshotOnNavigationEnabled(),
				travelOptions.getScreenshotDirectory(),
				new ElementLookup(this.driver, travelOptions.getElementWaitTimeout()));
		}
		// ElementLookup does all the waiting. An implicit wait would be added to each of its lookups.
		this.driver.manage().timeouts().implicitlyWait(Duration.ZERO);
		this.browserName = this.driver.getCapabilities().getBrowserName();
		this.browserVersion = this.driver.getCapabilities().getBrowserVersion();
		
		LOGGER.info("Using browser {} version {}", this.browserName, this.browserVersion);
	}

	@Override
	public IBrowserWindow getActiveWindow()
	{
		return this.windowManager.getActiveWindow();
	}

	@Override
	public IBrowserWindow switchToWindow(String windowName)
	{
		LOGGER.info("Switch to window [{}].", windowName);
		return this.windowManager.switchToWindow(windowName);
	}

	@Override
	public IBrowserWindow openNewWindow()
	{
		LOGGER.info("Openning new window.");
		return this.windowManager.openNewWindow();
	}

	/**
	 * {@inheritDoc}
	 *
	 * @return the visible cookies, never null; the returned list is unmodifiable
	 */
	@Override
	@SuppressWarnings("IllegalCatch")
	public List<SessionCookie> getCookies() throws XWebException
	{
		try
		{
			List<SessionCookie> cookies = this.driver.manage().getCookies().stream()
				.map(SeleniumSessionCookieMapper::fromSelenium)
				.collect(Collectors.toList());
			if(LOGGER.isDebugEnabled())
			{
				LOGGER.debug("Read {} cookie(s): {}", cookies.size(),
					cookies.stream().map(SessionCookie::getName).collect(Collectors.toList()));
			}
			return Collections.unmodifiableList(cookies);
		}
		catch(RuntimeException ex)
		{
			// Deliberately not chained: a Selenium exception message can contain cookie values.
			throw new XWebException("Failed to read cookies (" + ex.getClass().getSimpleName() + ").");
		}
	}

	@Override
	@SuppressWarnings("IllegalCatch")
	public void addCookie(SessionCookie cookie) throws XWebException
	{
		Objects.requireNonNull(cookie, "cookie");
		try
		{
			this.driver.manage().addCookie(SeleniumSessionCookieMapper.toSelenium(cookie));
			LOGGER.debug("Added cookie [{}] for domain [{}].", cookie.getName(), cookie.getDomain());
		}
		catch(RuntimeException ex)
		{
			// Deliberately not chained: Selenium's message can include the cookie's toString, which has its value.
			throw new XWebException(String.format("Failed to add cookie [%s] for domain [%s] (%s).",
				cookie.getName(), cookie.getDomain(), ex.getClass().getSimpleName()));
		}
	}

	@Override
	@SuppressWarnings("IllegalCatch")
	public void deleteAllCookies() throws XWebException
	{
		try
		{
			this.driver.manage().deleteAllCookies();
			LOGGER.debug("Deleted all cookies.");
		}
		catch(RuntimeException ex)
		{
			throw new XWebException("Failed to delete cookies (" + ex.getClass().getSimpleName() + ").");
		}
	}

	@Override
	public boolean supportsCookies()
	{
		return true;
	}

	@Override
	@SuppressWarnings("MagicNumber")
	public void exit()
	{
		LOGGER.info("Closing browser.");
		if("chrome".equals(this.browserName))
		{
		  int majorVersion = Integer.parseInt(this.browserVersion.split("[.]")[0]);
		  if(majorVersion <= 128 && majorVersion >= 123)
		  {
				this.driver.close();
		  }
		}
		this.driver.quit();
	}
}
