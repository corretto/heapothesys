// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArrayletTest {
  private ExtrememThread t;

  @BeforeEach
  void setUp() {
    t = ExtrememTestSupport.accountingThread();
  }

  private void assertRoundTrip(int maxSegmentLength, int length) {
    Arraylet<String> a =
      new Arraylet<String>(t, LifeSpan.Ephemeral, maxSegmentLength, length);
    assertEquals(length, a.length());
    for (int i = 0; i < length; i++)
      a.set(i, "v" + i);
    for (int i = 0; i < length; i++)
      assertEquals("v" + i, a.get(i));
  }

  @Test
  void roundTripsAcrossSegments() {
    assertRoundTrip(4, 30);
  }

  @Test
  void roundTripsWhenUnsegmented() {
    assertRoundTrip(0, 30);
  }

  @Test
  void overwritesExistingElement() {
    Arraylet<String> a = new Arraylet<String>(t, LifeSpan.Ephemeral, 4, 10);
    a.set(2, "first");
    assertEquals("first", a.get(2));
    a.set(2, "second");
    assertEquals("second", a.get(2));
  }
}
