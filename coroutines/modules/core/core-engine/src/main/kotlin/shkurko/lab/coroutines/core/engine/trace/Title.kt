package shkurko.lab.coroutines.core.engine.trace

import kotlinx.coroutines.CoroutineName

/**
 * Подпись корутины на таймлайне и в логе — для опытов, которые стоят в уроках до контекста корутины: там
 * `CoroutineName` был бы незнакомым словом с оговоркой в каждом описании. После урока о контексте опыты пишут
 * `CoroutineName` прямо.
 */
fun title(text: String): CoroutineName = CoroutineName(text)
