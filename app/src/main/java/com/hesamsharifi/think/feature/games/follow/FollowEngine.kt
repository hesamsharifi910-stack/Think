package com.hesamsharifi.think.feature.games.follow

import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.FollowShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Point2D(val x: Float, val y: Float) {
    fun distanceTo(other: Point2D): Float = hypot(x - other.x, y - other.y)
}

data class GraphEdge(val from: Int, val to: Int, val isOuter: Boolean, val length: Float)

/**
 * Connected geometric graph built from polygon vertices, outer edges, internal diagonals,
 * and all valid internal diagonal intersections so the dot moves strictly along visible lines.
 */
data class FollowGraph(
    val shape: FollowShape,
    val outerVertices: List<Point2D>,
    val nodes: List<Point2D>,
    val edges: List<GraphEdge>,
    val diagonalSegments: List<Pair<Point2D, Point2D>>
) {
    private val adjacency: Map<Int, List<GraphEdge>> = buildMap {
        nodes.indices.forEach { put(it, mutableListOf()) }
        edges.forEach { edge ->
            (get(edge.from) as MutableList).add(edge)
            (get(edge.to) as MutableList).add(
                GraphEdge(edge.to, edge.from, edge.isOuter, edge.length)
            )
        }
    }

    fun neighborsOf(nodeIndex: Int): List<GraphEdge> = adjacency[nodeIndex] ?: emptyList()

    fun interpolate(edge: GraphEdge, t: Float): Point2D {
        val a = nodes[edge.from]
        val b = nodes[edge.to]
        val clamped = t.coerceIn(0f, 1f)
        return Point2D(a.x + (b.x - a.x) * clamped, a.y + (b.y - a.y) * clamped)
    }

    companion object {
        private const val EPS = 1e-3f

        fun speedDpPerSec(difficulty: Difficulty): Float = when (difficulty) {
            Difficulty.EASY -> 320f
            Difficulty.MEDIUM -> 480f
            Difficulty.HARD -> 680f
        }

        /**
         * Builds a normalized graph in [-1, 1] space preserving exact geometry.
         */
        fun buildNormalized(shape: FollowShape): FollowGraph {
            val vertices = createNormalizedVertices(shape)
            val nodeList = vertices.toMutableList()
            val rawSegments = mutableListOf<Triple<Point2D, Point2D, Boolean>>()
            val diagonals = mutableListOf<Pair<Point2D, Point2D>>()

            val n = vertices.size
            for (i in 0 until n) {
                rawSegments.add(Triple(vertices[i], vertices[(i + 1) % n], true))
            }
            if (n > 3) {
                for (i in 0 until n) {
                    for (j in i + 2 until n) {
                        if (i == 0 && j == n - 1) continue
                        diagonals.add(vertices[i] to vertices[j])
                        rawSegments.add(Triple(vertices[i], vertices[j], false))
                    }
                }
            }

            fun findOrAddNode(pt: Point2D): Int {
                for (idx in nodeList.indices) {
                    if (nodeList[idx].distanceTo(pt) < EPS) return idx
                }
                nodeList.add(pt)
                return nodeList.lastIndex
            }

            // Collect split parameters t in [0, 1] for each segment from intersections with diagonals
            val splits = Array(rawSegments.size) { mutableListOf(0f, 1f) }
            for (i in rawSegments.indices) {
                if (rawSegments[i].third) continue // outer edges only meet at vertices
                val (a, b, _) = rawSegments[i]
                for (j in i + 1 until rawSegments.size) {
                    if (rawSegments[j].third) continue
                    val (c, d, _) = rawSegments[j]
                    val hit = segmentIntersection(a, b, c, d) ?: continue
                    val (_, t, u) = hit
                    if (t > EPS && t < 1f - EPS && u > EPS && u < 1f - EPS) {
                        splits[i].add(t)
                        splits[j].add(u)
                    }
                }
            }

            val uniqueEdgeKeys = HashSet<Long>()
            val edges = mutableListOf<GraphEdge>()
            for (i in rawSegments.indices) {
                val (a, b, isOuter) = rawSegments[i]
                val ts = splits[i].sorted()
                val cleaned = mutableListOf<Float>()
                for (t in ts) {
                    if (cleaned.isEmpty() || abs(t - cleaned.last()) > EPS) cleaned.add(t)
                }
                for (k in 0 until cleaned.lastIndex) {
                    val t0 = cleaned[k]
                    val t1 = cleaned[k + 1]
                    val p0 = Point2D(a.x + (b.x - a.x) * t0, a.y + (b.y - a.y) * t0)
                    val p1 = Point2D(a.x + (b.x - a.x) * t1, a.y + (b.y - a.y) * t1)
                    val idx0 = findOrAddNode(p0)
                    val idx1 = findOrAddNode(p1)
                    if (idx0 == idx1) continue
                    val lo = minOf(idx0, idx1)
                    val hi = maxOf(idx0, idx1)
                    val key = (lo.toLong() shl 32) or (hi.toLong() and 0xFFFFFFFFL)
                    if (uniqueEdgeKeys.add(key)) {
                        val len = nodeList[idx0].distanceTo(nodeList[idx1])
                        if (len > EPS) {
                            edges.add(GraphEdge(lo, hi, isOuter, len))
                        }
                    }
                }
            }
            return FollowGraph(shape, vertices, nodeList, edges, diagonals)
        }

        private fun createNormalizedVertices(shape: FollowShape): List<Point2D> {
            return when {
                shape.isRectangle -> listOf(
                    Point2D(-0.92f, -0.56f),
                    Point2D(0.92f, -0.56f),
                    Point2D(0.92f, 0.56f),
                    Point2D(-0.92f, 0.56f)
                )
                shape.isRhombus -> listOf(
                    Point2D(0f, -0.92f),
                    Point2D(0.68f, 0f),
                    Point2D(0f, 0.92f),
                    Point2D(-0.68f, 0f)
                )
                shape == FollowShape.SQUARE -> {
                    val r = 0.78f
                    listOf(
                        Point2D(-r, -r),
                        Point2D(r, -r),
                        Point2D(r, r),
                        Point2D(-r, r)
                    )
                }
                else -> {
                    val n = shape.sides
                    val startAngle = -PI / 2.0
                    List(n) { i ->
                        val angle = startAngle + (2.0 * PI * i) / n
                        Point2D((cos(angle) * 0.92).toFloat(), (sin(angle) * 0.92).toFloat())
                    }
                }
            }
        }

        private fun segmentIntersection(
            a: Point2D, b: Point2D, c: Point2D, d: Point2D
        ): Triple<Point2D, Float, Float>? {
            val rx = b.x - a.x
            val ry = b.y - a.y
            val sx = d.x - c.x
            val sy = d.y - c.y
            val denom = rx * sy - ry * sx
            if (abs(denom) < 1e-5f) return null
            val qpx = c.x - a.x
            val qpy = c.y - a.y
            val t = (qpx * sy - qpy * sx) / denom
            val u = (qpx * ry - qpy * rx) / denom
            if (t < 0f || t > 1f || u < 0f || u > 1f) return null
            return Triple(Point2D(a.x + t * rx, a.y + t * ry), t, u)
        }
    }
}

/**
 * Pure Kotlin continuous movement stepper guaranteeing connected path traversal with zero teleporting.
 */
data class FollowWalker(
    val currentEdge: GraphEdge,
    val progress: Float = 0f,
    val previousNode: Int = currentEdge.from
) {
    fun position(graph: FollowGraph): Point2D = graph.interpolate(currentEdge, progress)

    fun advance(
        graph: FollowGraph,
        distanceInGraphUnits: Float,
        random: RandomSource
    ): FollowWalker {
        var edge = currentEdge
        var prog = progress
        var remaining = distanceInGraphUnits.coerceAtLeast(0f)
        var prevNode = previousNode

        var guard = 0
        while (remaining > 0f && guard < 64) {
            guard++
            val distLeft = (1f - prog) * edge.length
            if (remaining < distLeft) {
                prog += if (edge.length > 0f) remaining / edge.length else 1f
                remaining = 0f
            } else {
                remaining -= distLeft
                val arrivedNode = edge.to
                val candidates = graph.neighborsOf(arrivedNode)
                if (candidates.isEmpty()) break
                val nonReverse = candidates.filter { it.to != edge.from }
                val nextEdge = when {
                    nonReverse.isNotEmpty() && random.nextDouble() < 0.85 ->
                        nonReverse[random.nextInt(nonReverse.size)]
                    else -> candidates[random.nextInt(candidates.size)]
                }
                prevNode = arrivedNode
                edge = nextEdge
                prog = 0f
            }
        }
        return FollowWalker(edge, prog.coerceIn(0f, 1f), prevNode)
    }

    companion object {
        fun initial(graph: FollowGraph, random: RandomSource): FollowWalker {
            val startVertex = random.nextInt(graph.outerVertices.size)
            val outgoing = graph.neighborsOf(startVertex)
            val firstEdge = outgoing.firstOrNull { it.isOuter } ?: outgoing.first()
            return FollowWalker(firstEdge, progress = 0f, previousNode = startVertex)
        }
    }
}
