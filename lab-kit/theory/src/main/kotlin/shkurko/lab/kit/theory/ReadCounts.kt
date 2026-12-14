package shkurko.lab.kit.theory

fun TheoryTopic.readCount(readIds: Set<String>): Int = cards.count { it.id in readIds }

fun TheoryPart.readCount(readIds: Set<String>): Int = topics.sumOf { it.readCount(readIds) }

internal fun Theory.readCount(readIds: Set<String>): Int = parts.sumOf { it.readCount(readIds) }

fun TheoryTopic.isDone(readIds: Set<String>): Boolean = isComplete(readCount(readIds), cards.size)

fun TheoryPart.isDone(readIds: Set<String>): Boolean = isComplete(readCount(readIds), cardCount)

/** Сколько всей теории прочитано, % — одно число для заголовка списка разделов и финала курса. */
fun Theory.percent(readIds: Set<String>): Int = percentOf(readCount(readIds), cardCount)

/** Прочитано целиком. Пустое пройденным не бывает: иначе раздел без карточек был бы с галочкой. */
internal fun isComplete(read: Int, total: Int): Boolean = total > 0 && read == total

/** Доля прочитанного, % — с округлением вниз: 100 только тогда, когда прочитано всё. */
internal fun percentOf(read: Int, total: Int): Int = if (total == 0) 0 else read * 100 / total
