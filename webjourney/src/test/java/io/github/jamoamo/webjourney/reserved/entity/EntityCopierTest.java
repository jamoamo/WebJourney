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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link EntityCopier}.
 */
public class EntityCopierTest
{
	public enum Kind
	{
		A, B
	}

	public static class Child
	{
		String id;
		Parent parent;
	}

	public static class Base
	{
		int baseValue;
	}

	public static class Parent extends Base
	{
		final String finalName = "fixed";
		String name;
		Integer boxed;
		Kind kind;
		LocalDate date;
		Date legacyDate;
		List<Child> children = new ArrayList<>();
		Map<String, List<String>> map = new HashMap<>();
		String[] array;
		Optional<Child> optional = Optional.empty();
		Child single;
	}

	public record Rec(String a)
	{
	}

	public static class NoDefaultConstructor
	{
		NoDefaultConstructor(String x)
		{
		}
	}

	@Test
	public void copiesNullAsNull()
	{
		assertNull(EntityCopier.copy(null));
	}

	@Test
	public void deepCopiesNestedEntitiesCollectionsMapsArraysAndInheritedFields()
	{
		Parent p = new Parent();
		p.baseValue = 7;
		p.name = "n";
		p.boxed = 5;
		p.kind = Kind.B;
		p.date = LocalDate.of(2000, 1, 2);
		p.legacyDate = new Date(1234);
		Child c = new Child();
		c.id = "c1";
		p.children.add(c);
		p.single = c;
		p.map.put("k", new ArrayList<>(List.of("v")));
		p.array = new String[]{"x", "y"};
		p.optional = Optional.of(c);

		Parent copy = EntityCopier.copy(p);

		assertNotSame(p, copy);
		assertEquals(7, copy.baseValue);
		assertEquals("n", copy.name);
		assertEquals(5, copy.boxed);
		assertSame(Kind.B, copy.kind);
		assertSame(p.date, copy.date);
		assertEquals(p.legacyDate, copy.legacyDate);
		assertNotSame(p.legacyDate, copy.legacyDate);
		assertNotSame(p.children, copy.children);
		assertNotSame(c, copy.children.get(0));
		assertEquals("c1", copy.children.get(0).id);
		assertSame(copy.children.get(0), copy.single, "shared references stay shared");
		assertSame(copy.single, copy.optional.orElseThrow());
		assertNotSame(p.map.get("k"), copy.map.get("k"));
		assertEquals(List.of("v"), copy.map.get("k"));
		assertNotSame(p.array, copy.array);
		assertEquals("y", copy.array[1]);
		assertEquals("fixed", copy.finalName);

		copy.children.get(0).id = "changed";
		assertEquals("c1", c.id);
	}

	@Test
	public void preservesCycles()
	{
		Parent p = new Parent();
		Child c = new Child();
		c.parent = p;
		p.single = c;

		Parent copy = EntityCopier.copy(p);

		assertSame(copy, copy.single.parent);
		assertNotSame(p, copy);
	}

	@Test
	public void failsLoudlyOnUnsupportedTypes()
	{
		assertThrows(IllegalArgumentException.class, () -> EntityCopier.copy(new Rec("a")));
		assertThrows(IllegalArgumentException.class, () -> EntityCopier.copy(new NoDefaultConstructor("a")));
		assertThrows(IllegalArgumentException.class, () -> EntityCopier.copy(new StringBuilder("a")));
	}
}
