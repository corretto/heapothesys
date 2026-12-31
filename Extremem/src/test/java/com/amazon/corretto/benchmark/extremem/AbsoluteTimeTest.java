// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbsoluteTimeTest {
  private ExtrememThread t;

  @BeforeEach
  void setUp() {
    t = ExtrememTestSupport.accountingThread();
  }

  @Test
  void storesSecondsAndNanos() {
    AbsoluteTime a = new AbsoluteTime(t, 100, 250);
    assertEquals(100, a.seconds());
    assertEquals(250, a.nanoseconds());
  }

  @Test
  void addsAndSubtractsRelativeTime() {
    AbsoluteTime base = new AbsoluteTime(t, 100, 0);
    RelativeTime delta = new RelativeTime(t, 5, 0);
    assertEquals(105, base.addRelative(t, delta).seconds());
    assertEquals(95, base.subtractRelative(t, delta).seconds());
  }

  @Test
  void differenceProducesRelativeTime() {
    AbsoluteTime later = new AbsoluteTime(t, 100, 0);
    AbsoluteTime earlier = new AbsoluteTime(t, 30, 0);
    RelativeTime diff = later.difference(t, earlier);
    assertEquals(70, diff.seconds());
  }

  @Test
  void addsUnits() {
    AbsoluteTime base = new AbsoluteTime(t, 0, 0);
    assertEquals(90, base.addSeconds(t, 90).seconds());
    assertEquals(120, base.addMinutes(t, 2).seconds());
    assertEquals(7200, base.addHours(t, 2).seconds());
    assertEquals(86400, base.addDay(t, 1).seconds());

    AbsoluteTime millis = base.addMillis(t, 1500);
    assertEquals(1, millis.seconds());
    assertEquals(500_000_000, millis.nanoseconds());
  }

  @Test
  void comparesChronologically() {
    AbsoluteTime a = new AbsoluteTime(t, 100, 0);
    AbsoluteTime laterNanos = new AbsoluteTime(t, 100, 5);
    AbsoluteTime laterSeconds = new AbsoluteTime(t, 101, 0);
    assertEquals(0, a.compare(new AbsoluteTime(t, 100, 0)));
    assertEquals(-1, a.compare(laterNanos));
    assertEquals(1, laterNanos.compare(a));
    assertEquals(-1, a.compare(laterSeconds));
  }

  @Test
  void copyConstructorReproducesInstant() {
    AbsoluteTime original = new AbsoluteTime(t, 100, 250);
    AbsoluteTime copy = new AbsoluteTime(t, original);
    assertEquals(original.seconds(), copy.seconds());
    assertEquals(original.nanoseconds(), copy.nanoseconds());
    assertEquals(0, copy.compare(original));
  }
}
