// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

// MemoryLog keeps its tally array private, so these tests exercise the
// one invariant it exposes to callers: a tally may be decremented only to
// undo a prior increment, and must never go negative.
class MemoryLogTest {

  @Test
  void shrinkingBelowZeroThrows() {
    MemoryLog log = new MemoryLog(LifeSpan.Ephemeral);
    assertThrows(IllegalStateException.class, () ->
      log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.PlainObject,
                     Polarity.Shrink, 1));
  }

  @Test
  void balancedExpandAndShrinkIsLegalUntilOverdrawn() {
    MemoryLog log = new MemoryLog(LifeSpan.Ephemeral);
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.PlainObject,
                   Polarity.Expand, 5);
    // Shrinking back to exactly zero is allowed.
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.PlainObject,
                   Polarity.Shrink, 5);
    // One more decrement drives the tally negative, which is rejected.
    assertThrows(IllegalStateException.class, () ->
      log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.PlainObject,
                     Polarity.Shrink, 1));
  }

  @Test
  void talliesAreTrackedIndependentlyPerFlavor() {
    MemoryLog log = new MemoryLog(LifeSpan.Ephemeral);
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.PlainObject,
                   Polarity.Expand, 2);
    // A different flavor is still at zero, so shrinking it is rejected
    // even though PlainObject has a positive tally.
    assertThrows(IllegalStateException.class, () ->
      log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                     Polarity.Shrink, 1));
  }
}
