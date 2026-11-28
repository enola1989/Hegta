package com.example.core.common

class CyclicDependencyException(message: String) : IllegalArgumentException(message)

/**
 * Deterministic 3-color DFS cycle guard for DAG task dependencies (FS/SS/FF/SF)
 * and hierarchical parent-child trees (multi-level subtasks & phase dependencies).
 */
object CycleGuard {

  private enum class VisitColor { WHITE, GRAY, BLACK }

  /**
   * Checks whether adding edge (fromId -> toId) to [existingEdges] introduces a directed cycle.
   */
  fun wouldCreateCycle(
    existingEdges: List<Pair<String, String>>,
    fromId: String,
    toId: String,
  ): Boolean {
    if (fromId == toId) return true
    val adjacency = HashMap<String, MutableList<String>>()
    for ((u, v) in existingEdges) {
      adjacency.getOrPut(u) { mutableListOf() }.add(v)
    }
    adjacency.getOrPut(fromId) { mutableListOf() }.add(toId)
    return hasCycle(adjacency)
  }

  /**
   * 3-color DFS cycle detector on any directed graph.
   */
  fun hasCycle(adjacency: Map<String, List<String>>): Boolean {
    val colors = HashMap<String, VisitColor>()
    val allNodes = HashSet<String>(adjacency.keys)
    adjacency.values.forEach { neighbors -> allNodes.addAll(neighbors) }

    fun dfs(node: String): Boolean {
      colors[node] = VisitColor.GRAY
      val neighbors = adjacency[node].orEmpty()
      for (next in neighbors) {
        when (colors[next] ?: VisitColor.WHITE) {
          VisitColor.GRAY -> return true
          VisitColor.WHITE -> if (dfs(next)) return true
          VisitColor.BLACK -> Unit
        }
      }
      colors[node] = VisitColor.BLACK
      return false
    }

    for (node in allNodes) {
      if ((colors[node] ?: VisitColor.WHITE) == VisitColor.WHITE) {
        if (dfs(node)) return true
      }
    }
    return false
  }

  /**
   * Validates assigning [candidateParentId] as the parent of [nodeId] in a tree
   * (such as multi-level subtasks). Rejects self-parenting, ancestor cycles, and
   * excessive depth beyond [maxDepth]. Returns computed 1-based depth level.
   */
  fun validateTreeParentAndComputeDepth(
    parentById: Map<String, String?>,
    nodeId: String,
    candidateParentId: String?,
    maxDepth: Int = 8,
  ): Int {
    if (candidateParentId == null) return 1
    if (candidateParentId == nodeId) {
      throw CyclicDependencyException("یک زیر‌وظیفه نمی‌تواند والد خودش باشد")
    }

    val updatedParents = parentById.toMutableMap()
    updatedParents[nodeId] = candidateParentId

    val visited = HashSet<String>()
    var current: String? = candidateParentId
    var depth = 1
    while (current != null) {
      if (current == nodeId || !visited.add(current)) {
        throw CyclicDependencyException("ساختار چرخه‌ای در سلسله‌مراتب زیر‌وظایف مجاز نیست")
      }
      depth += 1
      if (depth > maxDepth) {
        throw CyclicDependencyException("حداکثر عمق مجاز زیر‌وظایف ($maxDepth سطح) رعایت نشده است")
      }
      current = updatedParents[current]
    }
    return depth
  }
}
