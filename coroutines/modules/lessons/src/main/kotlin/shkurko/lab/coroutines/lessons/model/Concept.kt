package shkurko.lab.coroutines.lessons.model

/**
 * Понятие курса — узел графа. [needs] — без чего его не объяснить: введено раньше. [later] — второстепенное, на
 * что понятие может сослаться вперёд, пояснив на месте «зачем» (контекст → диспетчер: «уведёт на фоновый поток,
 * подробнее — позже»). [markers] — как узнать понятие в тексте карточки, описании и коде опыта.
 * [companionOf] — понятие-спутник: объясняется на карточке главного (`join` — на карточке `Job`), в предел новых
 * понятий урока не входит. Правила — docs/product/content/LESSONS.md, проверяют `LessonConceptsTest`, `LessonMethodTest`.
 */
class Concept(
    val title: String,
    val needs: List<Concept>,
    val later: List<Concept>,
    val markers: List<Regex>,
    val companionOf: Concept? = null,
) {
    override fun toString(): String = title
}

/**
 * Форма — как понятие встречается до своего урока, «магия»: урок, где форма впервые появляется, поясняет на месте,
 * зачем она, а механику оставляет на потом; дальше форма знакома. [pattern] — где форма в тексте: каждое вхождение
 * понятия должно лежать внутри неё; `null` — понятие знакомо по имени, в любом виде. Одна форма может прикрыть
 * несколько понятий одним пояснением (мост из колбэка — Continuation и suspendCancellableCoroutine).
 */
class Form(val title: String, val concepts: List<Concept>, val pattern: Regex? = null) {
    override fun toString(): String = title
}

/** Понятие знакомо по имени: можно встречать в любом виде, механика — в его уроке. */
fun Concept.byName(): Form = Form(title, listOf(this))

/** Метка API: идентификатор целиком (`Job`, но не `SupervisorJob`). */
fun api(name: String): Regex = Regex("""(?<![\p{L}\p{N}_])${Regex.escape(name)}(?![\p{L}\p{N}_])""")

/** Метка термина: основа слова в начале слова, без учёта регистра («контекст» → «контекста», «Контекст»). */
fun stem(start: String): Regex = Regex("""(?<![\p{L}\p{N}_])${Regex.escape(start)}""", RegexOption.IGNORE_CASE)
