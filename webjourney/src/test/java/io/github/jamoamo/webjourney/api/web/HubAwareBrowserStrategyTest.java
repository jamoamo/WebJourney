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
package io.github.jamoamo.webjourney.api.web;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import io.github.jamoamo.webjourney.api.IJourneyContext;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests that the journey's context, which carries its travel options, reaches the browser factories.
 */
class HubAwareBrowserStrategyTest
{
	private final IRemoteBrowserFactory remoteFactory = mock(IRemoteBrowserFactory.class);
	private final IBrowserFactory localFactory = mock(IBrowserFactory.class);
	private final IBrowserOptions options = mock(IBrowserOptions.class);
	private final IJourneyContext context = mock(IJourneyContext.class);
	private final IBrowser browser = mock(IBrowser.class);
	private HttpServer hub;

	@BeforeEach
	void startHub() throws IOException
	{
		this.hub = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		this.hub.createContext("/", exchange ->
		{
			exchange.sendResponseHeaders(200, -1);
			exchange.close();
		});
		this.hub.start();
	}

	@AfterEach
	void stopHub()
	{
		this.hub.stop(0);
	}

	@Test
	void remoteBrowser_isGivenTheJourneyContext()
	{
		when(this.remoteFactory.createBrowser(this.options, this.context)).thenReturn(this.browser);

		assertSame(this.browser, strategy(true).getPreferredBrowser(this.options, this.context));
	}

	@Test
	void localBrowser_isGivenTheJourneyContext()
	{
		when(this.localFactory.createBrowser(this.options, this.context)).thenReturn(this.browser);

		assertSame(this.browser, strategy(false).getPreferredBrowser(this.options, this.context));
	}

	@Test
	void localBrowserUsedAsAFallback_isGivenTheJourneyContext()
	{
		when(this.remoteFactory.createBrowser(any(), any())).thenThrow(new IllegalStateException("no hub"));
		when(this.localFactory.createBrowser(this.options, this.context)).thenReturn(this.browser);

		assertSame(this.browser, strategy(true).getPreferredBrowser(this.options, this.context));
	}

	@Test
	void browserWithoutAJourney_isCreatedFromItsOptionsAlone()
	{
		when(this.remoteFactory.createBrowser(this.options)).thenReturn(this.browser);

		assertSame(this.browser, strategy(true).getPreferredBrowser(this.options));
	}

	private HubAwareBrowserStrategy strategy(boolean hubEnabled)
	{
		when(this.remoteFactory.getHubConfiguration()).thenReturn(HubConfiguration.builder()
			.withUrl("http://localhost:" + this.hub.getAddress().getPort() + "/wd/hub")
			.withEnabled(hubEnabled)
			.build());
		return new HubAwareBrowserStrategy(this.remoteFactory, this.localFactory, true, false);
	}
}
