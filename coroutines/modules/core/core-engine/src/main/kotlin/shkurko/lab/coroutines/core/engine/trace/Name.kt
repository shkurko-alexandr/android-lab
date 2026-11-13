package shkurko.lab.coroutines.core.engine.trace

import kotlinx.coroutines.CoroutineName

/**
 * Подпись корутины на таймлайне и в логе — короткая запись `CoroutineName` для кода опытов: строки короче, а до урока
 * о контексте корутины `CoroutineName` был бы незнакомым словом. Урок о контексте называет её прямо.
 */
fun name(text: String): CoroutineName = CoroutineName(text)
