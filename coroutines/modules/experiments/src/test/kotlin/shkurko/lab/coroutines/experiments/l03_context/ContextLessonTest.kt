package shkurko.lab.coroutines.experiments.l03_context

import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class ContextLessonTest {

    @Test
    fun plusReplacesElementWithSameKey() {
        val context = CoroutineName("first") + Dispatchers.IO + CoroutineName("second")

        assertEquals("second", context[CoroutineName]?.name)
        assertSame(Dispatchers.IO, context[ContinuationInterceptor])
        assertNull(context.minusKey(CoroutineName)[CoroutineName])
    }

    @Test
    fun childInheritsElementsButGetsOwnJob() = runTest {
        withContext(RequestId("r-42") + CoroutineName("parent")) {
            val parentJob = currentCoroutineContext().job
            var childRequestId: String? = null
            var childName: String? = null
            var childJob: kotlinx.coroutines.Job? = null

            coroutineScope {
                launch {
                    childRequestId = currentRequestId()
                    childName = currentCoroutineContext()[CoroutineName]?.name
                    childJob = currentCoroutineContext().job
                }
            }

            assertEquals("r-42", childRequestId)
            assertEquals("parent", childName)
            assertNotSame(parentJob, childJob)
        }
    }

    @Test
    fun withContextChangesContextOnlyInsideBlock() = runTest {
        withContext(CoroutineName("outer")) {
            val inner = withContext(CoroutineName("inner")) { currentCoroutineContext()[CoroutineName]?.name }
            assertEquals("inner", inner)
            assertEquals("outer", currentCoroutineContext()[CoroutineName]?.name)
        }
    }

    @Test
    fun threadLocalAsContextElementIsAvailableOnAnyThread() = runTest {
        val plain = withContext(Dispatchers.Default) { currentUser.get() }
        val withElement = withContext(Dispatchers.Default + currentUser.asContextElement("bob")) { currentUser.get() }

        assertNull(plain)
        assertEquals("bob", withElement)
    }
}
