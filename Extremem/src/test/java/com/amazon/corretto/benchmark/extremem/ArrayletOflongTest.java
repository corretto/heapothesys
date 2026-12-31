// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArrayletOflongTest {
  private ExtrememThread t;

  @BeforeEach
  void setUp() {
    t = ExtrememTestSupport.accountingThread();
  }

  private void assertRoundTrip(int maxSegmentLength, int length) {
    ArrayletOflong a =
      new ArrayletOflong(t, LifeSpan.Ephemeral, maxSegmentLength, length);
    assertEquals(length, a.length());
    for (int i = 0; i < length; i++)
      a.set(i, -10L * i);
    for (int i = 0; i < length; i++)
      assertEquals(-10L * i, a.get(i));
  }

  @Test
  void roundTripsAcrossSegmentsOfFour() {
    assertRoundTrip(4, 56);
  }

  @Test
  void roundTripsAcrossSegmentsOfSeven() {
    assertRoundTrip(7, 61);
  }

  @Test
  void roundTripsWhenUnsegmented() {
    // max segment length 0 stores all elements in a single flat array.
    assertRoundTrip(0, 61);
  }

  @Test
  void overwritesExistingElement() {
    ArrayletOflong a = new ArrayletOflong(t, LifeSpan.Ephemeral, 4, 10);
    a.set(3, 99L);
    assertEquals(99L, a.get(3));
    a.set(3, -7L);
    assertEquals(-7L, a.get(3));
  }
}
