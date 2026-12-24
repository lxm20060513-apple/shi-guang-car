package moe.ouom.neriplayer.data.model.config

import org.junit.Assert.assertEquals
import org.junit.Test

class AppConfigSnapshotEntryCountTest {

    @Test
    fun `typed preference snapshots count entries of every type`() {
        val snapshot = TypedPreferenceSnapshot(
            booleans = mapOf("a" to true),
            floats = mapOf("b" to 1f),
            ints = mapOf("c" to 1, "d" to 2),
            longs = mapOf("e" to 1L),
            strings = mapOf("f" to "x")
        )

        assertEquals(6, snapshot.entryCount())
        assertEquals(0, TypedPreferenceSnapshot().entryCount())
    }
}
