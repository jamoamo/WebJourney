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
package io.github.jamoamo.webjourney.api.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link InMemoryEntityCache}.
 */
public class InMemoryEntityCacheTest
{
	public static class Item
	{
		private String name;
		private List<String> tags = new ArrayList<>();

		public Item()
		{
		}

		Item(String name, String... tags)
		{
			this.name = name;
			this.tags.addAll(List.of(tags));
		}
	}

	private static final String URL = "https://example.com/a";

	@Test
	public void getReturnsEmptyOnMiss()
	{
		assertTrue(new InMemoryEntityCache(10, Duration.ofMinutes(1)).get(Item.class, URL).isEmpty());
	}

	@Test
	public void putThenGetReturnsEqualButIndependentInstance()
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(10, Duration.ofMinutes(1));
		Item original = new Item("one", "x");
		cache.put(Item.class, URL, original);

		Item first = (Item) cache.get(Item.class, URL).orElseThrow();
		Item second = (Item) cache.get(Item.class, URL).orElseThrow();

		assertEquals("one", first.name);
		assertEquals(List.of("x"), first.tags);
		assertNotSame(original, first);
		assertNotSame(first, second);
	}

	@Test
	public void mutatingReturnedEntityDoesNotAffectCache()
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(10, Duration.ofMinutes(1));
		cache.put(Item.class, URL, new Item("one", "x"));

		Item returned = (Item) cache.get(Item.class, URL).orElseThrow();
		returned.name = "changed";
		returned.tags.add("y");

		Item again = (Item) cache.get(Item.class, URL).orElseThrow();
		assertEquals("one", again.name);
		assertEquals(List.of("x"), again.tags);
	}

	@Test
	public void mutatingPutArgumentDoesNotAffectCache()
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(10, Duration.ofMinutes(1));
		Item original = new Item("one", "x");
		cache.put(Item.class, URL, original);
		original.name = "changed";
		original.tags.clear();

		Item stored = (Item) cache.get(Item.class, URL).orElseThrow();
		assertEquals("one", stored.name);
		assertEquals(List.of("x"), stored.tags);
	}

	@Test
	public void keyIncludesEntityClass()
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(10, Duration.ofMinutes(1));
		cache.put(Item.class, URL, new Item("one"));
		assertTrue(cache.get(String.class, URL).isEmpty());
	}

	@Test
	public void evictsLeastRecentlyUsedWhenFull()
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(2, Duration.ofMinutes(1));
		cache.put(Item.class, "https://e.com/1", new Item("1"));
		cache.put(Item.class, "https://e.com/2", new Item("2"));
		cache.get(Item.class, "https://e.com/1"); // 2 is now the least recently used
		cache.put(Item.class, "https://e.com/3", new Item("3"));

		assertEquals(2, cache.size());
		assertTrue(cache.get(Item.class, "https://e.com/1").isPresent());
		assertTrue(cache.get(Item.class, "https://e.com/2").isEmpty());
		assertTrue(cache.get(Item.class, "https://e.com/3").isPresent());
	}

	@Test
	public void entriesExpireAfterTtlFromWrite()
	{
		AtomicLong now = new AtomicLong(1_000L);
		InMemoryEntityCache cache = new InMemoryEntityCache(10, Duration.ofNanos(100), now::get);
		cache.put(Item.class, URL, new Item("one"));

		now.set(1_099L);
		assertTrue(cache.get(Item.class, URL).isPresent(), "reads must not extend the TTL but entry is still live");
		now.set(1_100L);
		assertTrue(cache.get(Item.class, URL).isEmpty());
		assertEquals(0, cache.size());
	}

	@Test
	public void invalidateRemovesEntryAndInvalidateAllClears()
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(10, Duration.ofMinutes(1));
		cache.put(Item.class, "https://e.com/1", new Item("1"));
		cache.put(Item.class, "https://e.com/2", new Item("2"));
		cache.invalidate(Item.class, "https://e.com/1");
		assertTrue(cache.get(Item.class, "https://e.com/1").isEmpty());
		assertTrue(cache.get(Item.class, "https://e.com/2").isPresent());
		cache.invalidateAll();
		assertEquals(0, cache.size());
	}

	@Test
	public void nullEntityIsNotStored()
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(10, Duration.ofMinutes(1));
		cache.put(Item.class, URL, null);
		assertEquals(0, cache.size());
	}

	@Test
	public void rejectsInvalidBounds()
	{
		assertThrows(IllegalArgumentException.class, () -> new InMemoryEntityCache(0, Duration.ofMinutes(1)));
		assertThrows(IllegalArgumentException.class, () -> new InMemoryEntityCache(1, Duration.ZERO));
	}

	@Test
	public void concurrentAccessStaysBoundedAndConsistent() throws Exception
	{
		InMemoryEntityCache cache = new InMemoryEntityCache(50, Duration.ofMinutes(1));
		ExecutorService pool = Executors.newFixedThreadPool(8);
		List<Future<?>> futures = new ArrayList<>();
		for(int t = 0; t < 8; t++)
		{
			int seed = t;
			futures.add(pool.submit(() ->
			{
				for(int i = 0; i < 2_000; i++)
				{
					String url = "https://e.com/" + ((i * 7 + seed) % 200);
					cache.put(Item.class, url, new Item(url, "a", "b"));
					Optional<Object> got = cache.get(Item.class, url);
					got.ifPresent(o -> assertEquals(List.of("a", "b"), ((Item) o).tags));
				}
			}));
		}
		for(Future<?> f : futures)
		{
			f.get(30, TimeUnit.SECONDS);
		}
		pool.shutdownNow();
		assertTrue(cache.size() <= 50);
	}
}
