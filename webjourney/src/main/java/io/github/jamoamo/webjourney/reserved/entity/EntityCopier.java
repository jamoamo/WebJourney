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

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Deep copier for scraped entities.
 * <p>
 * Copies entity instances field by field (all non-static fields, including inherited ones), collections, maps,
 * arrays and {@link Optional}s. Immutable value types (primitives and their wrappers, strings, enums,
 * {@code java.time}, {@code java.math}, URIs, URLs, UUIDs) are shared. Cyclic references are preserved.
 * Anything else (records, types without a public no-args constructor, unknown JDK types) fails loudly with an
 * {@link IllegalArgumentException}.
 * <p>
 * <b>There is no gaurantee that backwards compatibility will be maintained for classes in reserved
 * packages</b>
 *
 * @author James Amoore
 */
public final class EntityCopier
{
	private static final String JAVA_PREFIX = "java.";

	private EntityCopier()
	{
	}

	/**
	 * Creates a deep copy of the object.
	 *
	 * @param <T>    the type of the object
	 * @param source the object to copy; may be null
	 *
	 * @return the independent copy, or null if the source is null
	 *
	 * @throws IllegalArgumentException if the object graph contains a type that cannot be copied
	 */
	@SuppressWarnings("unchecked")
	public static <T> T copy(T source)
	{
		return (T) copy(source, new IdentityHashMap<>());
	}

	private static Object copy(Object source, IdentityHashMap<Object, Object> visited)
	{
		if(source == null)
		{
			return null;
		}
		Class<?> type = source.getClass();
		if(isImmutable(type))
		{
			return source;
		}
		Object existing = visited.get(source);
		if(existing != null)
		{
			return existing;
		}
		if(type.isArray())
		{
			return copyArray(source, type, visited);
		}
		if(source instanceof Date)
		{
			return ((Date) source).clone();
		}
		if(source instanceof Optional)
		{
			return Optional.ofNullable(copy(((Optional<?>) source).orElse(null), visited));
		}
		if(source instanceof Collection)
		{
			return copyCollection((Collection<?>) source, visited);
		}
		if(source instanceof Map)
		{
			return copyMap((Map<?, ?>) source, visited);
		}
		return copyEntity(source, type, visited);
	}

	private static boolean isImmutable(Class<?> type)
	{
		if(type.isPrimitive() || type.isEnum() || Enum.class.isAssignableFrom(type))
		{
			return true;
		}
		String name = type.getName();
		return name.equals("java.lang.String")
			|| name.equals("java.lang.Boolean")
			|| name.equals("java.lang.Character")
			|| Number.class.isAssignableFrom(type) && name.startsWith("java.")
			|| name.startsWith("java.time.")
			|| name.equals("java.net.URI")
			|| name.equals("java.net.URL")
			|| name.equals("java.util.UUID")
			|| name.equals("java.util.Locale")
			|| name.equals("java.util.Currency");
	}

	private static Object copyArray(Object source, Class<?> type, IdentityHashMap<Object, Object> visited)
	{
		int length = Array.getLength(source);
		Object result = Array.newInstance(type.getComponentType(), length);
		visited.put(source, result);
		for(int i = 0; i < length; i++)
		{
			Array.set(result, i, copy(Array.get(source, i), visited));
		}
		return result;
	}

	@SuppressWarnings("unchecked")
	private static Object copyCollection(Collection<?> source, IdentityHashMap<Object, Object> visited)
	{
		Collection<Object> result;
		if(source instanceof SortedSet)
		{
			result = new TreeSet<>(((SortedSet<Object>) source).comparator());
		}
		else if(source instanceof Set)
		{
			result = new LinkedHashSet<>();
		}
		else if(source instanceof List)
		{
			result = new ArrayList<>(source.size());
		}
		else
		{
			throw unsupported(source.getClass());
		}
		visited.put(source, result);
		for(Object item : source)
		{
			result.add(copy(item, visited));
		}
		return result;
	}

	@SuppressWarnings("unchecked")
	private static Object copyMap(Map<?, ?> source, IdentityHashMap<Object, Object> visited)
	{
		Map<Object, Object> result = source instanceof SortedMap
			? new TreeMap<>(((SortedMap<Object, Object>) source).comparator())
			: new LinkedHashMap<>();
		visited.put(source, result);
		for(Map.Entry<?, ?> entry : source.entrySet())
		{
			result.put(copy(entry.getKey(), visited), copy(entry.getValue(), visited));
		}
		return result;
	}

	private static Object copyEntity(Object source, Class<?> type, IdentityHashMap<Object, Object> visited)
	{
		if(type.isRecord() || type.getName().startsWith(JAVA_PREFIX) || type.isAnonymousClass())
		{
			throw unsupported(type);
		}
		Object result = newInstance(type);
		visited.put(source, result);
		for(Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass())
		{
			for(Field field : c.getDeclaredFields())
			{
				if(Modifier.isStatic(field.getModifiers()) || field.isSynthetic())
				{
					continue;
				}
				copyField(field, source, result, visited);
			}
		}
		return result;
	}

	private static void copyField(Field field, Object source, Object target, IdentityHashMap<Object, Object> visited)
	{
		try
		{
			field.setAccessible(true);
			field.set(target, copy(field.get(source), visited));
		}
		catch(IllegalAccessException | RuntimeException ex)
		{
			if(ex instanceof IllegalArgumentException)
			{
				throw (IllegalArgumentException) ex;
			}
			throw new IllegalArgumentException("Unable to copy field " + field, ex);
		}
	}

	private static Object newInstance(Class<?> type)
	{
		try
		{
			Constructor<?> constructor = type.getDeclaredConstructor();
			constructor.setAccessible(true);
			return constructor.newInstance();
		}
		catch(ReflectiveOperationException | RuntimeException ex)
		{
			throw new IllegalArgumentException("Unable to instantiate " + type.getName()
				+ " (a no-args constructor is required to copy it)", ex);
		}
	}

	private static IllegalArgumentException unsupported(Class<?> type)
	{
		return new IllegalArgumentException("Cannot copy instances of " + type.getName());
	}
}
