package shkurko.lab.coroutines.core.engine.trace

/**
 * Короткое имя потока. В debug-режиме корутин к имени потока дописывается " @имя#id" — убираем.
 * Dispatchers.Default и Dispatchers.IO используют ОДИН общий пул потоков "DefaultDispatcher-worker-N".
 */
internal fun currentThreadName(): String = Thread.currentThread().name
    .substringBefore(" @")
    .replace("DefaultDispatcher-worker-", "worker-")
    .replace("kotlinx.coroutines.DefaultExecutor", "DefaultExecutor")
