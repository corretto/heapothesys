// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtrememHashSetTest {
  private ExtrememThread t;

  @BeforeEach
  void setUp() {
    t = ExtrememTestSupport.accountingThread();
  }

  @Test
  void addsContainsAndRemoves() {
    ExtrememHashSet<String> s =
      new ExtrememHashSet<String>(t, LifeSpan.Ephemeral);

    assertTrue(s.add(t, "alpha"));
    assertFalse(s.add(t, "alpha"));        // duplicate is rejected
    assertTrue(s.contains("alpha"));
    assertEquals(1, s.size());

    assertTrue(s.remove(t, "alpha"));
    assertFalse(s.contains("alpha"));
    assertEquals(0, s.size());
    assertFalse(s.remove(t, "alpha"));     // already gone
  }

  @Test
  void rejectsPlainAddAndRemove() {
    ExtrememHashSet<String> s =
      new ExtrememHashSet<String>(t, LifeSpan.Ephemeral);
    assertThrows(IllegalArgumentException.class, () -> s.add("x"));
    assertThrows(IllegalArgumentException.class, () -> s.remove("x"));
  }
}
