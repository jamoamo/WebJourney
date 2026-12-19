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

import io.github.jamoamo.webjourney.reserved.entity.EntityCopier;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * The default {@link IEntityCache}: an in-memory, thread-safe cache bounded by a maximum number of entries
 * (least recently used entries are evicted first) and a time-to-live measured from when an entry was written.
 * <p>
 * Entities are deep-copied on {@code put} and on {@code get}, so neither the caller of {@code put} nor any
 * caller of {@code get} shares mutable state with the cache.
 * <p>
 * The defaults can be overridden with the system properties {@value #MAX_ENTRIES_PROPERTY} (an integer) and
 * {@value #TTL_PROPERTY} (an ISO-8601 duration such as {@code PT12H}).
 *
 * @author James Amoore
 */
public final class InMemoryEntityCache implements IEntityCache
{
	/**
	 * System property for the maximum number of entries.
	 */
	public static final String MAX_ENTRIES_PROPERTY = "webjourney.entitycache.maxEntries";

	/**
	 * System property for the time-to-live (after write), as an ISO-8601 duration.
	 */
	public static final String TTL_PROPERTY = "webjourney.entitycache.ttl";

	/**
	 * The default maximum number of entries.
	 */
	public static final int DEFAULT_MAX_ENTRIES = 10_000;

	/**
	 * The default time-to-live.
	 */
	public static final Duration DEFAULT_TTL = Duration.ofHours(24);

	private static final String KEY_SEPARATOR = ":@:";

	private static final class CacheEntry
	{
		private final Object entity;
		private final long expiresAtNanos;

		CacheEntry(Object entity, long expiresAtNanos)
		{
			this.entity = entity;
			this.expiresAtNanos = expiresAtNanos;
		}
	}

	private final Object lock = new Object();
	private final LinkedHashMap<String, CacheEntry> entries;
	private final int maxEntries;
	private final long ttlNanos;
	private final LongSupplier nanoClock;

	/**
	 * Creates a cache using the defaults, or the values of the system properties if set.
	 */
	public InMemoryEntityCache()
	{
		this(maxEntriesFromSystem(), ttlFromSystem());
	}

	/**
	 * Creates a cache.
	 *
	 * @param maxEntries the maximum number of entries; must be positive.
	 * @param ttl        the time to live after write; must be positive.
	 */
	public InMemoryEntityCache(int maxEntries, Duration ttl)
	{
		this(maxEntries, ttl, System::nanoTime);
	}

	/**
	 * Creates a cache with a custom clock (for testing).
	 *
	 * @param maxEntries the maximum number of entries; must be positive.
	 * @param ttl        the time to live after write; must be positive.
	 * @param nanoClock  a monotonic nanosecond clock.
	 */
	public InMemoryEntityCache(int maxEntries, Duration ttl, LongSupplier nanoClock)
	{
		if(maxEntries <= 0)
		{
			throw new IllegalArgumentException("maxEntries must be positive");
		}
		if(ttl == null || ttl.isZero() || ttl.isNegative())
		{
			throw new IllegalArgumentException("ttl must be positive");
		}
		this.maxEntries = maxEntries;
		this.ttlNanos = ttl.toNanos();
		this.nanoClock = nanoClock;
		this.entries = new LinkedHashMap<>(16, 0.75f, true)
		{
			private static final long serialVersionUID = 1L;

			@Override
			protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest)
			{
				return size() > InMemoryEntityCache.this.maxEntries;
			}
		};
	}

	private static int maxEntriesFromSystem()
	{
		String value = System.getProperty(MAX_ENTRIES_PROPERTY);
		if(value == null || value.isBlank())
		{
			return DEFAULT_MAX_ENTRIES;
		}
		return Integer.parseInt(value.trim());
	}

	private static Duration ttlFromSystem()
	{
		String value = System.getProperty(TTL_PROPERTY);
		if(value == null || value.isBlank())
		{
			return DEFAULT_TTL;
		}
		return Duration.parse(value.trim());
	}

	private static String key(Class<?> entityType, String sourceUrl)
	{
		return entityType.getName() + KEY_SEPARATOR + sourceUrl;
	}

	@Override
	public Optional<Object> get(Class<?> entityType, String sourceUrl)
	{
		String key = key(entityType, sourceUrl);
		Object stored;
		synchronized(this.lock)
		{
			CacheEntry entry = this.entries.get(key);
			if(entry == null)
			{
				return Optional.empty();
			}
			if(this.nanoClock.getAsLong() - entry.expiresAtNanos >= 0)
			{
				this.entries.remove(key);
				return Optional.empty();
			}
			stored = entry.entity;
		}
		// Stored entities are never mutated, so copying outside the lock is safe.
		return Optional.of(EntityCopier.copy(stored));
	}

	@Override
	public void put(Class<?> entityType, String sourceUrl, Object entity)
	{
		if(entity == null)
		{
			return;
		}
		Object stored = EntityCopier.copy(entity);
		String key = key(entityType, sourceUrl);
		synchronized(this.lock)
		{
			this.entries.put(key, new CacheEntry(stored, this.nanoClock.getAsLong() + this.ttlNanos));
		}
	}

	@Override
	public void invalidate(Class<?> entityType, String sourceUrl)
	{
		synchronized(this.lock)
		{
			this.entries.remove(key(entityType, sourceUrl));
		}
	}

	@Override
	public void invalidateAll()
	{
		synchronized(this.lock)
		{
			this.entries.clear();
		}
	}

	/**
	 * Gets the current number of entries (including any expired entries not yet removed).
	 *
	 * @return the number of entries.
	 */
	public int size()
	{
		synchronized(this.lock)
		{
			return this.entries.size();
		}
	}
}
