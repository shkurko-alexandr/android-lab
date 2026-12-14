package shkurko.lab.coroutines.core.engine.trace

/** Ошибка одной строкой для лога: «IOException: сеть упала» — без пакета и многострочного хвоста. */
internal fun shortError(error: Throwable): String {
    val name = error::class.simpleName ?: "Throwable"
    return clip(firstLine(error)?.let { "$name: $it" } ?: name)
}

/** Суть ошибки для подписи дорожки: сообщение, а без него — имя класса. */
internal fun errorMessage(error: Throwable): String = clip(firstLine(error) ?: error::class.simpleName ?: "ошибка")

private fun firstLine(error: Throwable): String? = error.message?.lineSequence()?.first()?.trim()?.ifEmpty { null }

/** Длиннее — уже полотно на экран телефона. */
private const val MAX_LENGTH = 80

private fun clip(text: String) = if (text.length <= MAX_LENGTH) text else text.take(MAX_LENGTH - 1) + "…"
