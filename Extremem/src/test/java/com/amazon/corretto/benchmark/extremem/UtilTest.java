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
}
