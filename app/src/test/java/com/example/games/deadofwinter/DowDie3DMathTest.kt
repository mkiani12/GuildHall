package com.example.games.deadofwinter

import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.ui.components.DowDodecahedron3D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the real 3D dodecahedron topology and face-symbol distribution of the d12. */
class DowDie3DMathTest {
    @Test
    fun dodecahedronHasTwelvePentagonalFacesAndTwentyVertices() {
        assertEquals(12, DowDodecahedron3D.faces.size)
        val vertexCount = DowDodecahedron3D.faces.flatMap { it.vertices }
            .map { Triple(it.x, it.y, it.z) }
            .toSet()
            .size
        assertEquals(20, vertexCount)
        DowDodecahedron3D.faces.forEach { face ->
            assertEquals("Every d12 face is a pentagon", 5, face.vertices.size)
            assertEquals("Face normal must stay unique", 5, face.vertices.toSet().size)
            assertTrue("Face center must lie on the outward normal", face.normal.x * face.center.x + face.normal.y * face.center.y + face.normal.z * face.center.z > 0f)
            val planeDot = face.vertices.sumOf { (it.x * face.normal.x + it.y * face.normal.y + it.z * face.normal.z).toDouble() } / 5.0
            face.vertices.forEach { v ->
                val d = v.x * face.normal.x + v.y * face.normal.y + v.z * face.normal.z
                assertEquals("Pentagon vertices must be coplanar", planeDot, d.toDouble(), 1e-3)
            }
        }
        val counts = DowDodecahedron3D.faces.groupingBy { it.symbol }.eachCount()
        assertEquals(6, counts[DowExposureFace.BLANK])
        assertEquals(3, counts[DowExposureFace.WOUND])
        assertEquals(2, counts[DowExposureFace.FROSTBITE])
        assertEquals(1, counts[DowExposureFace.BITTEN])
    }
}
