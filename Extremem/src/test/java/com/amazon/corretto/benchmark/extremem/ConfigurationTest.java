// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0
package com.amazon.corretto.benchmark.extremem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationTest {
  private String dictionaryPath;

  @BeforeEach
  void setUp() throws Exception {
    // A small bundled dictionary avoids depending on /usr/share/dict/words,
    // which is not present on all build hosts.
    dictionaryPath =
      new File(getClass().getResource("/test-dictionary.txt").toURI())
        .getAbsolutePath();
  }

  // Build and initialize a Configuration from a valid, deliberately small
  // workload.  Dictionary and population sizes are kept small (and mutually
  // consistent) so the configuration passes validation without relying on
  // the production defaults; caller-supplied arguments are appended last so
  // they take precedence.
  private Configuration configure(String... extraArgs) {
    List<String> args = new ArrayList<String>();
    args.add("-dDictionaryFile=" + dictionaryPath);
    args.add("-dDictionarySize=100");
    args.add("-dNumCustomers=20");
    args.add("-dNumProducts=20");
    Collections.addAll(args, extraArgs);

    ExtrememThread t = ExtrememTestSupport.accountingThread();
    Configuration config = new Configuration(args.toArray(new String[0]));
    config.initialize(t);
    return config;
  }

  @Test
  void parsesUnsignedIntegerArguments() {
    Configuration config =
      configure("-dServerThreads=12", "-dCustomerThreads=50");
    assertEquals(12, config.ServerThreads());
    assertEquals(50, config.CustomerThreads());
    assertEquals(20, config.NumCustomers());
    assertEquals(20, config.NumProducts());
  }

  @Test
  void parsesBooleanArguments() {
    Configuration config =
      configure("-dFastAndFurious=true", "-dReportCSV=true");
    assertTrue(config.FastAndFurious());
    assertTrue(config.ReportCSV());
  }

  @Test
  void parsesFloatArguments() {
    Configuration config =
      configure("-dBuyThreshold=0.25", "-dSaveForLaterThreshold=0.5");
    assertEquals(0.25f, config.BuyThreshold());
    assertEquals(0.5f, config.SaveForLaterThreshold());
  }

  @Test
  void parsesTimeArguments() {
    Configuration config =
      configure("-dSimulationDuration=2m", "-dWarmupDuration=30s");
    assertEquals(120, config.SimulationDuration().seconds());
    assertEquals(30, config.WarmupDuration().seconds());
  }

  @Test
  void appliesDefaultsWhenArgumentsAbsent() {
    Configuration config = configure();
    assertEquals(10, config.ServerThreads());
    assertEquals(1440, config.CustomerThreads());
    assertEquals(10, config.BrowsingHistoryQueueCount());
    assertFalse(config.FastAndFurious());
    assertFalse(config.ReportCSV());
  }

  @Test
  void lastValueWinsForRepeatedArgument() {
    Configuration config =
      configure("-dServerThreads=12", "-dServerThreads=15");
    assertEquals(15, config.ServerThreads());
  }

  @Test
  void exposesDictionarySizeAndFile() {
    Configuration config = configure("-dDictionarySize=123");
    assertEquals(123, config.DictionarySize());
    assertEquals(dictionaryPath, config.DictionaryFile());
  }
}
