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
package io.github.jamoamo.webjourney.reserved.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.jamoamo.webjourney.annotation.Constant;
import io.github.jamoamo.webjourney.api.IJourneyContext;
import io.github.jamoamo.webjourney.api.IJourneyPassenger;
import io.github.jamoamo.webjourney.api.IRetryPolicy;
import io.github.jamoamo.webjourney.api.ITravelOptions;
import io.github.jamoamo.webjourney.api.RetryPolicyBuilder;
import io.github.jamoamo.webjourney.api.entity.InMemoryEntityCache;
import java.net.URL;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Tests that the entity creating converters consult the entity cache before navigating.
 */
public class EntityCacheLookupTest
{
	public static class Entity
	{
		private List<SubEntity> subEntities;
		private SubEntity single;
	}

	public static class SubEntity
	{
		@Constant("Value")
		private String field;

		public String getField()
		{
			return this.field;
		}

		public void setField(String field)
		{
			this.field = field;
		}
	}

	private static final String SOURCE = "https://Some.URL/player/1#top";

	private InMemoryEntityCache cache;
	private ITravelOptions options;
	private IJourneyContext journeyContext;
	private IJourneyPassenger passenger;
	private IValueReader reader;
	private EntityCreationContext context;
	private IRetryPolicy retryPolicy;

	@BeforeEach
	public void setUp() throws Exception
	{
		this.cache = new InMemoryEntityCache(100, Duration.ofMinutes(5));
		this.options = Mockito.mock(ITravelOptions.class);
		Mockito.when(this.options.isEntityCacheEnabled()).thenReturn(true);
		Mockito.when(this.options.getEntityCache()).thenReturn(this.cache);
		this.passenger = Mockito.mock(IJourneyPassenger.class);
		this.journeyContext = Mockito.mock(IJourneyContext.class);
		Mockito.when(this.journeyContext.getOptions()).thenReturn(this.options);
		Mockito.when(this.journeyContext.getJourneyPassengers()).thenReturn(List.of(this.passenger));
		this.reader = Mockito.mock(IValueReader.class);
		this.retryPolicy = RetryPolicyBuilder.builder().maxRetries(1).delay(Duration.ofMillis(1)).build();
		this.context = new EntityCreationContext(new EntityDefn<>(Entity.class), this.retryPolicy, this.journeyContext);
	}

	private EntitiesCreatorConverter entitiesConverter() throws Exception
	{
		EntityFieldDefn fieldDefn = Mockito.mock(EntityFieldDefn.class);
		Mockito.when(fieldDefn.getField()).thenReturn(Entity.class.getDeclaredField("subEntities"));
		return new EntitiesCreatorConverter(fieldDefn);
	}

	private EntityCreatorConverter entityConverter() throws Exception
	{
		return new EntityCreatorConverter(SubEntity.class, Entity.class.getDeclaredField("single"));
	}

	@Test
	public void missNavigatesOnceStoresUnderSourceUrlThenHitSkipsNavigation() throws Exception
	{
		EntitiesCreatorConverter converter = entitiesConverter();

		List<Object> first = converter.convertValue(Collections.singletonList(SOURCE), this.reader, new ArrayList<>(),
			this.context);
		Mockito.verify(this.reader, Mockito.times(1)).navigateTo(Mockito.any(URL.class));
		assertEquals(1, this.cache.size());
		assertTrue(this.cache.get(SubEntity.class, "https://some.url/player/1").isPresent());

		List<Object> second = converter.convertValue(Collections.singletonList(SOURCE), this.reader, new ArrayList<>(),
			this.context);

		Mockito.verify(this.reader, Mockito.times(1)).navigateTo(Mockito.any(URL.class));
		assertEquals("Value", ((SubEntity) second.get(0)).getField());
		assertNotSame(first.get(0), second.get(0));
	}

	@Test
	public void hitSkipsNavigateBackAndBalancesListenerEvents() throws Exception
	{
		SubEntity cached = new SubEntity();
		cached.setField("Cached");
		this.cache.put(SubEntity.class, "https://some.url/player/1", cached);

		Object result = entityConverter().convertValue(SOURCE, this.reader, new ArrayList<>(), this.context);

		assertEquals("Cached", ((SubEntity) result).getField());
		Mockito.verify(this.reader, Mockito.never()).navigateTo(Mockito.any(URL.class));
		Mockito.verify(this.reader, Mockito.never()).navigateBack();
		Mockito.verify(this.passenger, Mockito.times(1)).entityScrapeStarted(Mockito.any());
		Mockito.verify(this.passenger, Mockito.times(1)).entityScrapeCompleted(Mockito.any());
	}

	@Test
	public void singleEntityConverterCachesAndSkipsOnSecondCall() throws Exception
	{
		EntityCreatorConverter converter = entityConverter();
		converter.convertValue(SOURCE, this.reader, new ArrayList<>(), this.context);
		converter.convertValue(SOURCE, this.reader, new ArrayList<>(), this.context);
		Mockito.verify(this.reader, Mockito.times(1)).navigateTo(Mockito.any(URL.class));
	}

	@Test
	public void failedCreationIsNotCached() throws Exception
	{
		Mockito.doThrow(new XValueReaderException(new Exception("boom"))).when(this.reader)
			.navigateTo(Mockito.any(URL.class));

		assertThrows(XConversionException.class,
			() -> entityConverter().convertValue(SOURCE, this.reader, new ArrayList<>(), this.context));

		assertEquals(0, this.cache.size());
	}

	@Test
	public void disabledCacheAlwaysNavigates() throws Exception
	{
		Mockito.when(this.options.isEntityCacheEnabled()).thenReturn(false);
		EntityCreatorConverter converter = entityConverter();
		converter.convertValue(SOURCE, this.reader, new ArrayList<>(), this.context);
		converter.convertValue(SOURCE, this.reader, new ArrayList<>(), this.context);

		Mockito.verify(this.reader, Mockito.times(2)).navigateTo(Mockito.any(URL.class));
		assertEquals(0, this.cache.size());
	}

	@Test
	public void noJourneyContextMeansNoCaching() throws Exception
	{
		EntityCreationContext bare = new EntityCreationContext(new EntityDefn<>(Entity.class), this.retryPolicy);
		EntityCreatorConverter converter = entityConverter();
		converter.convertValue(SOURCE, this.reader, new ArrayList<>(), bare);
		converter.convertValue(SOURCE, this.reader, new ArrayList<>(), bare);
		Mockito.verify(this.reader, Mockito.times(2)).navigateTo(Mockito.any(URL.class));
	}

	@Test
	public void failingCacheIsTreatedAsMissAndDoesNotFailScrape() throws Exception
	{
		io.github.jamoamo.webjourney.api.entity.IEntityCache broken =
			Mockito.mock(io.github.jamoamo.webjourney.api.entity.IEntityCache.class);
		Mockito.when(broken.get(Mockito.any(), Mockito.anyString())).thenThrow(new IllegalStateException("db down"));
		Mockito.doThrow(new IllegalStateException("db down")).when(broken)
			.put(Mockito.any(), Mockito.anyString(), Mockito.any());
		Mockito.when(this.options.getEntityCache()).thenReturn(broken);

		Object result = entityConverter().convertValue(SOURCE, this.reader, new ArrayList<>(), this.context);

		assertEquals("Value", ((SubEntity) result).getField());
		Mockito.verify(this.reader, Mockito.times(1)).navigateTo(Mockito.any(URL.class));
	}

	@Test
	public void nullSourceReturnsNull() throws Exception
	{
		assertNull(entityConverter().convertValue(null, this.reader, new ArrayList<>(), this.context));
	}
}
