// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RelativeTimeTest {
  private ExtrememThread t;

  @BeforeEach
  void setUp() {
    t = ExtrememTestSupport.accountingThread();
  }

  @Test
  void storesSecondsAndNanos() {
    RelativeTime r = new RelativeTime(t, 5, 250);
    assertEquals(5, r.seconds());
    assertEquals(250, r.nanoseconds());
    assertFalse(r.isNegative());
  }

  @Test
  void normalizesNanosOverflowIntoSeconds() {
    RelativeTime r = new RelativeTime(t, 1, 1_500_000_000);
    assertEquals(2, r.seconds());
    assertEquals(500_000_000, r.nanoseconds());
  }

  @Test
  void normalizesNegativeNanos() {
    RelativeTime r = new RelativeTime(t, 5, -1);
    assertEquals(4, r.seconds());
    assertEquals(999_999_999, r.nanoseconds());
  }

  @Test
  void addsSecondsMinutesHoursDays() {
    RelativeTime base = new RelativeTime(t, 0, 0);
    assertEquals(90, base.addSeconds(t, 90).seconds());
    assertEquals(120, base.addMinutes(t, 2).seconds());
    assertEquals(7200, base.addHours(t, 2).seconds());
    assertEquals(2 * 24 * 3600, base.addDay(t, 2).seconds());
  }

  @Test
  void addsMillisMicrosNanos() {
    RelativeTime base = new RelativeTime(t, 0, 0);

    RelativeTime millis = base.addMillis(t, 1500);
    assertEquals(1, millis.seconds());
    assertEquals(500_000_000, millis.nanoseconds());

    RelativeTime micros = base.addMicros(t, 2_000_000);
    assertEquals(2, micros.seconds());
    assertEquals(0, micros.nanoseconds());

    RelativeTime nanos = base.addNanos(t, 1_500_000_000);
    assertEquals(1, nanos.seconds());
    assertEquals(500_000_000, nanos.nanoseconds());
  }

  @Test
  void addsSubtractsAndDeltasRelativeTimes() {
    RelativeTime a = new RelativeTime(t, 10, 0);
    RelativeTime b = new RelativeTime(t, 3, 0);
    assertEquals(13, a.addRelative(t, b).seconds());
    assertEquals(7, a.subtractRelative(t, b).seconds());
    assertEquals(7, a.delta(t, b).seconds());
  }

  @Test
  void multipliesAndDivides() {
    RelativeTime a = new RelativeTime(t, 10, 0);
    assertEquals(30, a.multiplyBy(t, 3).seconds());
    assertEquals(5, a.divideBy(t, 2).seconds());
    assertEquals(5.0, a.divideBy(new RelativeTime(t, 2, 0)), 1e-9);
  }

  @Test
  void comparesChronologically() {
    RelativeTime a = new RelativeTime(t, 10, 0);
    RelativeTime laterNanos = new RelativeTime(t, 10, 5);
    RelativeTime laterSeconds = new RelativeTime(t, 11, 0);
    assertEquals(0, a.compare(new RelativeTime(t, 10, 0)));
    assertEquals(-1, a.compare(laterNanos));
    assertEquals(1, laterNanos.compare(a));
    assertEquals(-1, a.compare(laterSeconds));
  }

  @Test
  void microsecondsTruncate() {
    RelativeTime a = new RelativeTime(t, 2, 500_000);
    assertEquals(2_000_500, a.microseconds());
  }
}
