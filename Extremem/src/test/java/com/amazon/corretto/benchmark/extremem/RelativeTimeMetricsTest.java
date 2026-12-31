// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RelativeTimeMetricsTest {
  private ExtrememThread t;
  private RelativeTimeMetrics metrics;

  @BeforeEach
  void setUp() {
    t = ExtrememTestSupport.accountingThread();
    metrics = new RelativeTimeMetrics(t, LifeSpan.Ephemeral);
  }

  @Test
  void recordsCountAndSum() {
    metrics.addToLog(100);
    metrics.addToLog(200);
    metrics.addToLog(300);
    assertEquals(3, metrics.total_entries);
    assertEquals(600, metrics.accumulated_microseconds);
  }

  @Test
  void tracksSmallestAndLargest() {
    metrics.addToLog(500);
    metrics.addToLog(50);
    metrics.addToLog(1500);
    metrics.addToLog(300);
    assertEquals(50, metrics.sis);
    assertEquals(1500, metrics.lis);
    assertEquals(4, metrics.total_entries);
    assertEquals(2350, metrics.accumulated_microseconds);
  }

  @Test
  void clampsNegativeValuesToZero() {
    metrics.addToLog(-5);
    assertEquals(1, metrics.total_entries);
    assertEquals(0, metrics.accumulated_microseconds);
    assertEquals(0, metrics.sis);
    assertEquals(0, metrics.lis);
  }

  @Test
  void resetClearsAccumulators() {
    metrics.addToLog(100);
    metrics.addToLog(200);
    metrics.reset();
    assertEquals(0, metrics.total_entries);
    assertEquals(0, metrics.accumulated_microseconds);
    assertEquals(0, metrics.biu);
  }
}
