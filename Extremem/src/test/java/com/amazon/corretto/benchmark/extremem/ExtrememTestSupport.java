// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

// Shared helpers for the Extremem regression tests.
final class ExtrememTestSupport {
  private ExtrememTestSupport() {}

  // Most Extremem objects charge their allocation to an ExtrememThread's
  // memory logs.  Tests that exercise those objects need a thread only as
  // an accounting sink, so a Bootstrap thread is instantiated but never
  // started (the same placeholder pattern used by the classes' own main
  // methods).  A null Configuration is sufficient as long as the test
  // avoids services that read configuration (e.g. dictionary words).
  static ExtrememThread accountingThread() {
    return new Bootstrap(null, 42L);
  }
}
