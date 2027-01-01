// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UtilTest {
  private ExtrememThread t;

  @BeforeEach
  void setUp() {
    t = ExtrememTestSupport.accountingThread();
  }

  @Test
  void i2sGeneratesBase26Labels() {
    assertEquals("a", Util.i2s(t, 0));
    assertEquals("b", Util.i2s(t, 1));
    assertEquals("z", Util.i2s(t, 25));
    assertEquals("ba", Util.i2s(t, 26));
    assertEquals("bb", Util.i2s(t, 27));
  }

  @Test
  void decimalDigitsMatchesDigitCountAtBoundaries() {
    assertEquals(1, Util.decimalDigits(0));
    assertEquals(1, Util.decimalDigits(9));
    assertEquals(2, Util.decimalDigits(10));
    assertEquals(2, Util.decimalDigits(99));      // previously returned 3
    assertEquals(3, Util.decimalDigits(100));
    assertEquals(10, Util.decimalDigits(9_999_999_999L));   // previously 11
    assertEquals(11, Util.decimalDigits(10_000_000_000L));  // previously 12
    assertEquals(19, Util.decimalDigits(Long.MAX_VALUE));
  }

  @Test
  void decimalDigitsAgreesWithStringLengthAcrossMagnitudes() {
    // Check every power-of-ten boundary and a value just below it.
    long value = 1;
    for (int digits = 1; digits <= 18; digits++) {
      assertEquals(Long.toString(value).length(), Util.decimalDigits(value));
      assertEquals(Long.toString(value - 1).length(),
                   Util.decimalDigits(value - 1));
      value *= 10;
    }
  }
}
