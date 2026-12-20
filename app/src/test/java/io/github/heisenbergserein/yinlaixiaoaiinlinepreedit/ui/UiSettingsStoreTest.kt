// 验证生产装配读回、进程重建恢复和设置写入顺序。

package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiSettingsStoreTest {
    @Test
    fun productionFactoryReadsPersistedSettingsIntoExistingStateFlow() {
        val expected = UiSettings(
            design = UiDesign.MD,
            monet = false,
        )
        val preferences = FakeUiSettingsPreferences(expected)
        val state = MutableStateFlow(UiSettings())

        val store = createUiSettingsStateStore(preferences, state)

        assertEquals(expected, store.state.value)
        assertEquals(expected, state.value)
    }

    @Test
    fun newStoreAndStateFlowRestoreSettingsAfterProcessDeath() {
        val preferences = FakeUiSettingsPreferences()
        val firstState = MutableStateFlow(UiSettings())
        val firstStore = createUiSettingsStateStore(preferences, firstState)
        val expected = UiSettings(
            design = UiDesign.MD,
            monet = true,
        )

        firstStore.update { expected }

        val restoredState = MutableStateFlow(UiSettings())
        val restoredStore = createUiSettingsStateStore(preferences, restoredState)

        assertNotSame(firstState, restoredState)
        assertEquals(expected, restoredStore.state.value)
        assertEquals(expected, restoredState.value)
    }

    @Test
    fun applyAndCommitAreOrderedAndCleanStateDoesNotCommitAgain() {
        val preferences = FakeUiSettingsPreferences()
        val store = createUiSettingsStateStore(preferences)

        assertFalse(store.isDirty)
        store.update { it.copy(design = UiDesign.MD) }

        assertTrue(store.isDirty)
        assertEquals(listOf("apply"), preferences.operations.map { it.first })

        assertTrue(store.persistNow())
        assertFalse(store.isDirty)
        assertTrue(store.persistNow())
        assertEquals(listOf("apply", "commit"), preferences.operations.map { it.first })
    }

    @Test
    fun laterRevisionWinsWhenAnApplyIsStillWritingAnOlderSnapshot() {
        val preferences = FakeUiSettingsPreferences(blockFirstApply = true)
        val store = createUiSettingsStateStore(preferences)
        val firstFailure = AtomicReference<Throwable?>()
        val secondFailure = AtomicReference<Throwable?>()
        val firstFinished = CountDownLatch(1)
        val secondFinished = CountDownLatch(1)

        val firstThread = thread {
            try {
                store.update { it.copy(design = UiDesign.MD) }
            } catch (failure: Throwable) {
                firstFailure.set(failure)
            } finally {
                firstFinished.countDown()
            }
        }

        assertTrue(preferences.firstApplyEntered.await(2, TimeUnit.SECONDS))

        val expected = UiSettings(
            design = UiDesign.MD,
            monet = true,
        )
        val secondThread = thread {
            try {
                store.update { it.copy(monet = true) }
            } catch (failure: Throwable) {
                secondFailure.set(failure)
            } finally {
                secondFinished.countDown()
            }
        }

        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
        while (store.state.value != expected && System.nanoTime() < deadline) {
            Thread.yield()
        }
        assertEquals(expected, store.state.value)

        preferences.releaseFirstApply.countDown()
        assertTrue(firstFinished.await(2, TimeUnit.SECONDS))
        assertTrue(secondFinished.await(2, TimeUnit.SECONDS))
        firstThread.join(2_000)
        secondThread.join(2_000)

        assertNull(firstFailure.get())
        assertNull(secondFailure.get())
        assertEquals(expected, preferences.readSettings())
        assertEquals(expected, preferences.operations.last().second)
        assertTrue(store.persistNow())
        assertEquals(expected, preferences.readSettings())
    }

    private class FakeUiSettingsPreferences(
        initialSettings: UiSettings = UiSettings(),
        blockFirstApply: Boolean = false,
    ) : UiSettingsPreferences {
        private val lock = Any()
        private var persistedSettings = initialSettings
        private var shouldBlockFirstApply = blockFirstApply

        val operations = mutableListOf<Pair<String, UiSettings>>()
        val firstApplyEntered = CountDownLatch(1)
        val releaseFirstApply = CountDownLatch(1)

        override fun readSettings(): UiSettings =
            synchronized(lock) { persistedSettings }

        override fun apply(settings: UiSettings): Boolean {
            val shouldBlock = synchronized(lock) {
                if (shouldBlockFirstApply) {
                    shouldBlockFirstApply = false
                    true
                } else {
                    false
                }
            }

            if (shouldBlock) {
                firstApplyEntered.countDown()
                if (!releaseFirstApply.await(2, TimeUnit.SECONDS)) {
                    return false
                }
            }

            synchronized(lock) {
                persistedSettings = settings
                operations += "apply" to settings
            }
            return true
        }

        override fun commit(settings: UiSettings): Boolean {
            synchronized(lock) {
                persistedSettings = settings
                operations += "commit" to settings
            }
            return true
        }
    }
}
