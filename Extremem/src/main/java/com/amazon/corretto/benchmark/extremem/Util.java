// Copyright Amazon.com, Inc. or its affiliates.  All Rights Reserved.
// SPDX-License-Identifier: Apache-2.0

package com.amazon.corretto.benchmark.extremem;

import java.util.Collection;
import java.util.logging.Logger;
import java.util.logging.Level;

class Util {

  static final boolean Is64BitJVM = is64Bit();

  /* Every String object (even substrings) is presumed to consist of
   * the following information:
   *   A reference to array of byte[] for latin, char[] for other.
   *   The length of the array represents the String length.
   *   A byte indicating encoding used (8-bit or 16-bit or hybrid...)
   *   An int hash
   */

  // Sizes are measured in bytes.
  static final int SizeOfBoolean = 1; // Can't represent a single bit.
  static final int SizeOfByte = 1;
  static final int SizeOfChar = 2;
  static final int SizeOfShort = 2;
  static final int SizeOfInt = 4;
  static final int SizeOfFloat = 4;
  static final int SizeOfLong = 8;
  static final int SizeOfDouble = 8;
  // Treat compressed OOPS representation as if it requires 8 bytes.
  static final int SizeOfReference = Is64BitJVM? 8: 4;

  static final int InitialHashMapArraySize = 16;

  static Logger logger = Logger.getGlobal();

  /*
   * Generic utilities
   */

  static void internalError(String msg) {
    System.err.print("Internal error: ");
    System.err.println(msg);
    System.exit(-1);
  }

  static void fatalException(String msg, Throwable t) {
    System.err.print("Intercepted fatal exception: ");
    System.err.println(msg);
    logger.log(Level.SEVERE, msg, t);
    printException(t);
    System.exit(-1);
  }

  static void printException(Throwable t) {
    logger.log(Level.INFO, t.getMessage(), t);
  }

  // Use this service, without a message, when there is a strong
  // likelihood that we are out of memory and any attempt to print
  // a message will result in exceptions, thereby circumventing the exit
  // attempt.
  static void severeInternalError() {
    System.exit(-1);
  }

  static boolean is64Bit() {
    return Is64Bit.is64bit0();
  }

  /**
   * Return a string that is uniquely associated with the unsigned integer
   * value of index.
   *
   * The code that invokes this service is expected to account for the
   * returned String object's memory eventually becoming garbage,
   * possibly adjusting the accounting of its LifeSpan along the way
   * to becoming garbage.
   */
  static String i2s(ExtrememThread t, int index) {
    if (index == 0) {
      // Allocate a new String so caller can deal with result consistently.
      ephemeralString(t, 1);
      return new String("a");
    } else {
      String result = "";
      int result_len = 0;
      while (index > 0) {
        result = "abcdefghijklmnopqrstuvwxyz".charAt(index % 26) + result;
        int capacity = ephemeralStringBuilder(t, 1);
        capacity = ephemeralStringBuilderAppend(t, 1, capacity, result_len);
        if (result_len > 0)
          abandonEphemeralString(t, result_len);
        index /= 26;
        result_len++;
        ephemeralStringBuilderToString(t, result_len, capacity);
      }
      return result;
    }
  }

  // Returned string is presumed to have Ephemeral lifespan.
  static String randomString(ExtrememThread t,
                             int length, Configuration config) {
    String result = "";
    int capacity = Util.ephemeralStringBuilder(t, 0);
    int count = 0;
    for (int i = 0; i < length; i++) {
      if (result.length() > 0) {
        result += " ";
        capacity = Util.ephemeralStringBuilderAppend(t, count, capacity, 1);
        count += 1;
      }
      String new_word = config.arbitraryWord(t);
      int len = new_word.length();
      result += new_word;
      capacity = Util.ephemeralStringBuilderAppend(t, count, capacity, len);
      count += len;
    }
    // Assume StringBuilder converted to String result
    Util.ephemeralStringBuilderToString(t, count, capacity);
    return result;
  }

  /*
   * Memory accounting utilities for autoboxed types
   */

  static void ephemeralLong(ExtrememThread t) {
    MemoryLog log = t.memoryLog();
    Polarity Grow = Polarity.Expand;
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.PlainObject, Grow, 1);
    log.accumulate(LifeSpan.Ephemeral,
                   MemoryFlavor.ObjectRSB, Grow, Util.SizeOfLong);
  }

  static void abandonEphemeralLong(ExtrememThread t) {
    MemoryLog garbage = t.garbageLog();
    Polarity Grow = Polarity.Expand;
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.PlainObject, Grow, 1);
    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.ObjectRSB, Grow, Util.SizeOfLong);
  }

  static void nonEphemeralLong(ExtrememThread t, LifeSpan ls) {
    MemoryLog log = t.memoryLog();
    Polarity Grow = Polarity.Expand;
    log.accumulate(ls, MemoryFlavor.PlainObject, Grow, 1);
    log.accumulate(ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfLong);
  }

  static void abandonNonEphemeralLong(ExtrememThread t, LifeSpan ls) {
    MemoryLog garbage = t.garbageLog();
    Polarity Grow = Polarity.Expand;
    garbage.accumulate(ls, MemoryFlavor.PlainObject, Grow, 1);
    garbage.accumulate(ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfLong);
  }

  /*
   * Memory accounting utilities for arrays
   */

  static void ephemeralReferenceArray(ExtrememThread t, int len) {
    MemoryLog log = t.memoryLog();
    Polarity Grow = Polarity.Expand;
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject, Grow, 1);
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayReference, Grow, len);
  }

  static void abandonEphemeralReferenceArray(ExtrememThread t, int len) {
    MemoryLog garbage = t.garbageLog();
    Polarity Grow = Polarity.Expand;
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject, Grow, 1);
    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.ArrayReference, Grow, len);
  }

  static void ephemeralRSBArray(ExtrememThread t, int len, int element_size) {
    MemoryLog log = t.memoryLog();
    Polarity Grow = Polarity.Expand;
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject, Grow, 1);
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayRSB, Grow,
                   len * element_size);
  }

  static void abandonEphemeralRSBArray(ExtrememThread t,
                                       int len, int element_size) {
    MemoryLog garbage = t.garbageLog();
    Polarity Grow = Polarity.Expand;
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject, Grow, 1);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayRSB, Grow,
                       len * element_size);
  }

  static void referenceArray(ExtrememThread t, LifeSpan ls, long len) {
    MemoryLog log = t.memoryLog();
    Polarity Grow = Polarity.Expand;
    log.accumulate(ls, MemoryFlavor.ArrayObject, Grow, 1);
    log.accumulate(ls, MemoryFlavor.ArrayReference, Grow, len);
  }

  static void abandonReferenceArray(ExtrememThread t, LifeSpan ls, long len) {
    MemoryLog garbage = t.garbageLog();
    Polarity Grow = Polarity.Expand;
    garbage.accumulate(ls, MemoryFlavor.ArrayObject, Grow, 1);
    garbage.accumulate(ls, MemoryFlavor.ArrayReference, Grow, len);
  }

  // Convert an ephemeral String[length] array to have ls LifeSpan.
  // The Strings referenced from the array are presumed to have no shorter
  // LifeSpan than ls.
  static void convertStringArray(ExtrememThread t, LifeSpan ls, int length) {
    MemoryLog log = t.memoryLog();
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                   Polarity.Shrink, 1);
    log.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayReference,
                   Polarity.Shrink, length);
    log.accumulate(ls, MemoryFlavor.ArrayObject, Polarity.Expand, 1);
    log.accumulate(ls, MemoryFlavor.ArrayReference, Polarity.Expand, length);
  }

  static void abandonStringArray(ExtrememThread t, LifeSpan ls, int length) {
    MemoryLog garbage = t.garbageLog();

    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                       Polarity.Expand, 1);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayReference,
                       Polarity.Expand, length);
  }

  /*
   * Memory accounting utilities for TreeMap
   */

  /**
   * A TreeMap has root reference, int size and modification_count.
   *
   * Each entry in the TreeMap is represented by an Entry object,
   * comprised of reference fields key, content, left, right, parent;
   * and boolean field color (for balancing the tree).
   */
  static void tallyTreeMap(long tree_entries,
                           MemoryLog log, LifeSpan ls, Polarity p) {
    log.accumulate (ls, MemoryFlavor.PlainObject, p, 1);
    log.accumulate (ls, MemoryFlavor.ObjectReference, p, 1);
    log.accumulate (ls, MemoryFlavor.ObjectRSB, p, 2 * Util.SizeOfInt);

    // Entry Node representations
    log.accumulate (ls, MemoryFlavor.PlainObject, p, tree_entries);
    log.accumulate (ls, MemoryFlavor.ObjectReference, p, tree_entries * 5);
    log.accumulate (ls, MemoryFlavor.ObjectRSB, p,
                    tree_entries * Util.SizeOfBoolean);
  }

  static void createTreeNode(ExtrememThread t, LifeSpan ls) {
    Polarity Grow = Polarity.Expand;
    MemoryLog memory = t.memoryLog();
    memory.accumulate (ls, MemoryFlavor.PlainObject, Grow, 1);
    memory.accumulate (ls, MemoryFlavor.ObjectReference, Grow, 5);
    memory.accumulate (ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfBoolean);
  }

  static void abandonTreeNode(ExtrememThread t, LifeSpan ls) {
    Polarity Grow = Polarity.Expand;
    MemoryLog garbage = t.garbageLog();
    garbage.accumulate (ls, MemoryFlavor.PlainObject, Grow, 1);
    garbage.accumulate (ls, MemoryFlavor.ObjectReference, Grow, 5);
    garbage.accumulate (ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfBoolean);
  }

  /*
   * Memory accounting utilities for HashMap
   */

  // Compute the size of the array required to represent count entries.
  static int computeHashCapacity(int count, float load_factor, int capacity) {
    while (count > (int) (capacity * load_factor))
      capacity *= 2;
    return capacity;
  }

  static void createHashMap(ExtrememThread t, LifeSpan ls) {
    int capacity = InitialHashMapArraySize;
    MemoryLog log = t.memoryLog();
    Polarity Grow = Polarity.Expand;

    // A HashMap object is represented by an int size, an int
    // modification count field, an int expand threshold count
    // representing the count at which the array will next be
    // expanded, and a float load factor.
    log.accumulate (ls, MemoryFlavor.PlainObject, Grow, 1);
    // Account for array reference
    log.accumulate (ls, MemoryFlavor.ObjectReference, Grow, 1);
    // Account for count, threshold, next_expand, and load factor
    log.accumulate (ls, MemoryFlavor.ObjectRSB, Grow,
                    3 * Util.SizeOfInt + Util.SizeOfFloat);

    // Account for referenced array
    log.accumulate (ls, MemoryFlavor.ArrayObject, Grow, 1);
    log.accumulate (ls, MemoryFlavor.ArrayReference, Grow, capacity);
  }

  static void abandonHashMap(ExtrememThread t, LifeSpan ls,
                             float load_factor, Collection c) {
    MemoryLog garbage = t.garbageLog();
    Polarity Grow = Polarity.Expand;

    int size = c.size();
    int capacity = computeHashCapacity(size, load_factor,
                                       InitialHashMapArraySize);

    // A HashMap object is represented by an int size, an int
    // modification count field, an int expand threshold count
    // representing the count at which the array will next be
    // expanded, and a float load factor.
    garbage.accumulate(ls, MemoryFlavor.PlainObject, Grow, 1);
    // Account for array reference
    garbage.accumulate(ls, MemoryFlavor.ObjectReference, Grow, 1);
    // Account for count, threshold, next_expand, and load factor
    garbage.accumulate(ls, MemoryFlavor.ObjectRSB, Grow,
                       3 * Util.SizeOfInt + Util.SizeOfFloat);

    // Account for referenced array
    garbage.accumulate(ls, MemoryFlavor.ArrayObject, Grow, 1);
    garbage.accumulate(ls, MemoryFlavor.ArrayReference, Grow, capacity);

    tallyHashNodes(garbage, ls, Grow, size);
  }

  // Account for the HashMap nodes.  Each node consists of a key,
  //  content, and next reference fields and an int hash_code field.

  // Account for creation of one HashMap Node.
  static void createHashNode(ExtrememThread t, LifeSpan ls) {
    Polarity Grow = Polarity.Expand;
    MemoryLog memory = t.memoryLog();
    memory.accumulate (ls, MemoryFlavor.PlainObject, Grow, 1);
    memory.accumulate (ls, MemoryFlavor.ObjectReference, Grow, 3);
    memory.accumulate (ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfInt);
  }

  // Account for garbage collection of one HashMap Node.
  static void abandonHashNode(ExtrememThread t, LifeSpan ls) {
    Polarity Grow = Polarity.Expand;
    MemoryLog garbage = t.garbageLog();
    garbage.accumulate (ls, MemoryFlavor.PlainObject, Grow, 1);
    garbage.accumulate (ls, MemoryFlavor.ObjectReference, Grow, 3);
    garbage.accumulate (ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfInt);
  }

  // Account for n HashNodes
  static void tallyHashNodes(MemoryLog l, LifeSpan ls, Polarity p, int n) {
    l.accumulate(ls, MemoryFlavor.PlainObject, p, n);
    l.accumulate (ls, MemoryFlavor.ObjectReference, p, n * 3);
    l.accumulate (ls, MemoryFlavor.ObjectRSB, p, n * Util.SizeOfInt);

  }

  // Usie addHashEntry and abandonHashEntry to adjust the number of
  // Hash entries without endeavoring to account for changes in the
  // underlying hash table array.
  static void addHashEntry(ExtrememThread t, LifeSpan ls) {
    MemoryLog log = t.memoryLog();
    Polarity Grow = Polarity.Expand;
    // Identify that one node of HashMap representation has become garbage.
    // Each node consists of a key, content, and next reference fields
    // and an int hash_code field.
    log.accumulate (ls, MemoryFlavor.PlainObject, Grow, 1);
    log.accumulate (ls, MemoryFlavor.ObjectReference, Grow, 3);
    log.accumulate (ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfInt);
  }

  static void abandonHashEntry(ExtrememThread t, LifeSpan ls) {
    MemoryLog garbage = t.garbageLog();
    Polarity Grow = Polarity.Expand;
    // Identify that one node of HashMap representation has become garbage.
    // Each node consists of a key, content, and next reference fields
    // and an int hash_code field.
    garbage.accumulate (ls, MemoryFlavor.PlainObject, Grow, 1);
    garbage.accumulate (ls, MemoryFlavor.ObjectReference, Grow, 3);
    garbage.accumulate (ls, MemoryFlavor.ObjectRSB, Grow, Util.SizeOfInt);
  }

  /**
   * A HashMap object consists of an array, a long count field, a
   * float load_factor field.  The length of the array is:
   *
   *   16: if count < load_factor * 16
   *   count / load_factor: larger values of count
   *
   * The count argument of tallyHashMap() represents the current
   * number of entries within the HashMap table.  This method assumes
   * that the associated HashMap object has not significantly
   * decreased its count.  (Otherwise, its assessment of accompanying
   * array size may be incorrect.)
   */
  static void tallyHashMap(MemoryLog log, LifeSpan ls, Polarity p,
                           int count, float load_factor) {
    int initial_array_capacity = (int) (InitialHashMapArraySize * load_factor);
    int capacity = computeHashCapacity(count, load_factor,
                                       InitialHashMapArraySize);

    // A HashMap object is represented by an int size, an int
    // modification count field, an int expand threshold count
    // representing the count at which the array will next be
    // expanded, and a float load factor.
    log.accumulate (ls, MemoryFlavor.PlainObject, p, 1);
    // Account for array reference
    log.accumulate (ls, MemoryFlavor.ObjectReference, p, 1);
    // Account for count, threshold, next_expand, and load factor
    log.accumulate (ls, MemoryFlavor.ObjectRSB, p,
                    (3 * Util.SizeOfInt + Util.SizeOfFloat));

    // Account for referenced array
    log.accumulate (ls, MemoryFlavor.ArrayObject, p, 1);
    log.accumulate (ls, MemoryFlavor.ArrayReference, p, capacity);

    // Each value stored into the HashMap is represented by a Node
    // object.  Each Node object consists of a key, content, and next
    //  reference fields and an int hash_code field.
    //
    // Account for the Node entries.
    log.accumulate (ls, MemoryFlavor.PlainObject, p, count);
    log.accumulate (ls, MemoryFlavor.ObjectReference, p, count * 3);
    log.accumulate (ls, MemoryFlavor.ObjectRSB, p, count * Util.SizeOfInt);
  }

  /*
   * Memory accounting utilities for HashSet
   */

  /* Account for the HashSet representations associated with name and
   * descriptor indexes used for Product lookups.  This accounting
   * does not include memory to represent the individual Long
   * entitities that are inserted into the HashSet.
   */
  private static void
  tallyHashSetIterator(MemoryLog log, LifeSpan ls, Polarity p) {
    // Assume a HashSetIterator maintains the following information:
    //  A reference to the associated HashSet
    //  A snapshot of the associated HashSet's modification count
    //  An index for the "current" bucket within the HashSet's array
    //  A pointer to the next Node within a linked list of Nodes
    //    associated with the "current bucket"
    log.accumulate(ls, MemoryFlavor.PlainObject, p, 1);
    // Account for int fields: expected modification count, current
    // bucket index
    log.accumulate(ls, MemoryFlavor.ObjectRSB, p, 2 * Util.SizeOfInt);
    // Account for reference fields: the HashSet, next Node
    log.accumulate(ls, MemoryFlavor.ObjectReference, p, 2);
  }

  static void createEphemeralHashSetIterator(ExtrememThread t) {
    tallyHashSetIterator(t.memoryLog(), LifeSpan.Ephemeral, Polarity.Expand);
  }

  static void abandonEphemeralHashSetIterator(ExtrememThread t) {
    tallyHashSetIterator(t.garbageLog(), LifeSpan.Ephemeral, Polarity.Expand);
  }

  /*
   * Memory accounting utilities for StringBuilder
   */

  // returns capacity.  count is length of initial String.
  static int ephemeralStringBuilder(ExtrememThread t, int count) {
    final int InitialStringBuilderCapacity = 16;
    int capacity = count + InitialStringBuilderCapacity;
    t.memoryLog().accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringBuilder,
                             Polarity.Expand, 1);
    t.memoryLog().accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                             Polarity.Expand, 1);
    t.memoryLog().accumulate(LifeSpan.Ephemeral,
                             MemoryFlavor.StringBuilderData,
                             Polarity.Expand, capacity);
    return capacity;
  }

  // Returns new capacity of StringBuilder.  Prefer to work with known
  // capacity rather than taking string lengths as it is more
  // efficient and avoids prempature conversion of StringBuilders to
  // Strings.  Also, expect that a good compiler will constant-fold a
  // strlen() invocation on a literal string constant.
  static int ephemeralStringBuilderAppend(ExtrememThread t,
                                          int count_b4, int capacity_b4,
                                          int appendage_length) {
    if(appendage_length <= (capacity_b4 - count_b4))
      return capacity_b4;
    else {
      int new_linear_capacity = count_b4 + appendage_length;
      int new_2x_capacity = capacity_b4 * 2 + 2;
      int new_capacity = ((new_linear_capacity > new_2x_capacity)?
                          new_linear_capacity: new_2x_capacity);
      t.garbageLog().accumulate(LifeSpan.Ephemeral,
                                MemoryFlavor.StringBuilderData,
                                Polarity.Expand, capacity_b4);
      t.garbageLog().accumulate(LifeSpan.Ephemeral,
                                MemoryFlavor.ArrayObject,
                                Polarity.Expand, 1);
      t.memoryLog().accumulate(LifeSpan.Ephemeral,
                               MemoryFlavor.StringBuilderData,
                               Polarity.Expand, new_capacity);
      t.memoryLog().accumulate(LifeSpan.Ephemeral,
                               MemoryFlavor.ArrayObject,
                               Polarity.Expand, 1);
      return new_capacity;
    }
  }

  // Discard the StringBuilder and its backing store.  Allocate string
  // and its backing store.
  static void ephemeralStringBuilderToString(ExtrememThread t,
                                             int count, int capacity) {
    MemoryLog garbage = t.garbageLog();
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringBuilder,
                       Polarity.Expand, 1);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                       Polarity.Expand, 1);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringBuilderData,
                       Polarity.Expand, capacity);

    MemoryLog memory = t.memoryLog();
    memory.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringObject,
                      Polarity.Expand, 1);
    memory.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                      Polarity.Expand, 1);
    memory.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringData,
                      Polarity.Expand, count);
  }

  static void abandonEphemeralStringBuilder(ExtrememThread t,
                                            int count, int capacity) {
    t.garbageLog().accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringBuilder,
                              Polarity.Expand, 1);
    t.garbageLog().accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                              Polarity.Expand, 1);
    t.garbageLog().accumulate(LifeSpan.Ephemeral,
                              MemoryFlavor.StringBuilderData,
                              Polarity.Expand, capacity);
  }

  /*
   * Memory accounting utilities for String
   */

  // Return the number of decimal digits required to represent val.
  // val is assumed to be non-negative.  (Long.MAX_VALUE has 19 digits.)
  static int decimalDigits(long val) {
    if (val < 10L) return 1;
    if (val < 100L) return 2;
    if (val < 1000L) return 3;
    if (val < 10000L) return 4;
    if (val < 100000L) return 5;
    if (val < 1000000L) return 6;
    if (val < 10000000L) return 7;
    if (val < 100000000L) return 8;
    if (val < 1000000000L) return 9;
    if (val < 10000000000L) return 10;
    if (val < 100000000000L) return 11;
    if (val < 1000000000000L) return 12;
    if (val < 10000000000000L) return 13;
    if (val < 100000000000000L) return 14;
    if (val < 1000000000000000L) return 15;
    if (val < 10000000000000000L) return 16;
    if (val < 100000000000000000L) return 17;
    if (val < 1000000000000000000L) return 18;
    return 19;
  }

  static void abandonNonEphemeralString(ExtrememThread t,
                                        LifeSpan ls, int len) {
    MemoryLog garbage = t.garbageLog();

    garbage.accumulate(ls, MemoryFlavor.StringObject, Polarity.Expand, 1);
    garbage.accumulate(ls, MemoryFlavor.ArrayObject, Polarity.Expand, 1);
    garbage.accumulate(ls, MemoryFlavor.StringData, Polarity.Expand, len);
  }

  static void ephemeralString(ExtrememThread t, int len) {
    MemoryLog log = t.memoryLog();
    log.accumulate(LifeSpan.Ephemeral,
                   MemoryFlavor.StringObject, Polarity.Expand, 1);
    log.accumulate(LifeSpan.Ephemeral,
                   MemoryFlavor.ArrayObject, Polarity.Expand, 1);
    log.accumulate(LifeSpan.Ephemeral,
                   MemoryFlavor.StringData, Polarity.Expand, len);
  }

  /* Move accounting of Ephemeral String of length len to category ls. */
  static void convertEphemeralString(ExtrememThread t, LifeSpan ls, int len) {
    MemoryLog log = t.memoryLog();
    log.accumulate(LifeSpan.Ephemeral,
                   MemoryFlavor.StringObject, Polarity.Shrink, 1);
    log.accumulate(LifeSpan.Ephemeral,
                   MemoryFlavor.ArrayObject, Polarity.Shrink, 1);
    log.accumulate(LifeSpan.Ephemeral,
                   MemoryFlavor.StringData, Polarity.Shrink, len);

    log.accumulate(ls, MemoryFlavor.StringObject, Polarity.Expand, 1);
    log.accumulate(ls, MemoryFlavor.ArrayObject, Polarity.Expand, 1);
    log.accumulate(ls, MemoryFlavor.StringData, Polarity.Expand, len);
  }

  static void abandonEphemeralString(ExtrememThread t, int len) {
    MemoryLog garbage = t.garbageLog();

    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.StringObject, Polarity.Expand, 1);
    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.ArrayObject, Polarity.Expand, 1);
    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.StringData, Polarity.Expand, len);
  }

  static void abandonEphemeralString(ExtrememThread t, String s) {
    MemoryLog garbage = t.garbageLog();
    int len = s.length();
    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.StringObject, Polarity.Expand, 1);
    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.ArrayObject, Polarity.Expand, 1);
    garbage.accumulate(LifeSpan.Ephemeral,
                       MemoryFlavor.StringData, Polarity.Expand, len);
  }

  static void abandonEphemeralStrings(ExtrememThread t,
                                      int num_strings, int cumulative_len) {
    MemoryLog garbage = t.garbageLog();

    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringObject,
                       Polarity.Expand, num_strings);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                       Polarity.Expand, num_strings);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringData,
                       Polarity.Expand, cumulative_len);
  }

  static void abandonIdenticalEphemeralStrings(ExtrememThread t,
                                               int num_strings, int len) {
    MemoryLog garbage = t.garbageLog();

    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringObject,
                       Polarity.Expand, num_strings);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.ArrayObject,
                       Polarity.Expand, num_strings);
    garbage.accumulate(LifeSpan.Ephemeral, MemoryFlavor.StringData,
                       Polarity.Expand, num_strings * len);
  }

  static void tallyString(MemoryLog log, LifeSpan ls, Polarity p, int len) {
    log.accumulate(ls, MemoryFlavor.StringObject, p, 1);
    log.accumulate(ls, MemoryFlavor.ArrayObject, p, 1);
    log.accumulate(ls, MemoryFlavor.StringData, p, len);
  }

  static void tallyStrings(MemoryLog log, LifeSpan ls, Polarity p,
                           int string_count, long cumulative_len) {
    log.accumulate(ls, MemoryFlavor.StringObject, p, string_count);
    log.accumulate(ls, MemoryFlavor.ArrayObject, p, string_count);
    log.accumulate(ls, MemoryFlavor.StringData, p, cumulative_len);
  }
}
