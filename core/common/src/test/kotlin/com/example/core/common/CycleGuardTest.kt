package com.example.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleGuardTest {

  @Test
  fun `wouldCreateCycle detects self loops and transitive cycles`() {
    val edges = listOf(
      "T1" to "T2",
      "T2" to "T3",
    )
    assertTrue(CycleGuard.wouldCreateCycle(edges, "T1", "T1"))
    assertTrue(CycleGuard.wouldCreateCycle(edges, "T3", "T1"))
    assertTrue(CycleGuard.wouldCreateCycle(edges, "T2", "T1"))
    // Valid DAG diamond T1 -> T4, T3 -> T4 does NOT create a cycle
    assertFalse(CycleGuard.wouldCreateCycle(edges, "T1", "T4"))
    assertFalse(CycleGuard.wouldCreateCycle(edges + ("T1" to "T4"), "T3", "T4"))
  }

  @Test
  fun `validateTreeParentAndComputeDepth rejects self and ancestor cycles and enforces max depth`() {
    val parents = mapOf(
      "S1" to null,
      "S2" to "S1",
      "S3" to "S2",
    )

    assertEquals(1, CycleGuard.validateTreeParentAndComputeDepth(parents, "S4", null))
    assertEquals(4, CycleGuard.validateTreeParentAndComputeDepth(parents, "S4", "S3"))

    var caughtCycle = false
    try {
      CycleGuard.validateTreeParentAndComputeDepth(parents, "S1", "S3")
    } catch (_: CyclicDependencyException) {
      caughtCycle = true
    }
    assertTrue("Expected CyclicDependencyException when assigning descendant as parent", caughtCycle)

    var caughtDepth = false
    try {
      CycleGuard.validateTreeParentAndComputeDepth(parents, "S4", "S3", maxDepth = 3)
    } catch (_: CyclicDependencyException) {
      caughtDepth = true
    }
    assertTrue("Expected depth exception when exceeding maxDepth", caughtDepth)
  }
}
