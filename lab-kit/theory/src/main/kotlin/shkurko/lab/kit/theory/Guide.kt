package shkurko.lab.kit.theory

/**
 * Обучалка — карточки о самом приложении (docs/product/specs/guide.md). Общие — здесь, от курса — о чём он
 * ([about]), как устроен опыт ([experiment]; опытов нет — null), есть ли уроки ([hasLessons]) и версии библиотек
 * ([libraries]). Это не теория: прогресса и отзывов у карточек нет.
 */
class Guide(
    val about: TheoryCard,
    val libraries: List<Library>,
    val experiment: TheoryCard? = null,
    val hasLessons: Boolean = false,
) {
    val cards: List<TheoryCard> = listOfNotNull(
        about,
        pagingCard,
        experiment,
        feedbackCard,
        findingCard,
        resetCard(hasLessons),
        updatesCard(libraries),
    )

    /** Библиотека, с которой собраны примеры курса: «Turbine 1.2». */
    data class Library(val name: String, val version: String)
}

private val pagingCard = TheoryCard(
    id = "guide-paging",
    title = "Как листать",
    subtitle = "попробуй прямо здесь",
    definition = "Карточки листаются одной рукой:\n" +
        "• тап по карточке — дальше;\n" +
        "• тап по левой трети — назад;\n" +
        "• свайп и стрелки ‹ › внизу — то же самое.\n" +
        "А \"Продолжить\" на первой странице темы ведёт сразу туда, где ты остановился.\n" +
        "Полоска сверху показывает, где ты. Пройденное на ней становится зелёным.\n" +
        "После последней карточки темы откроется следующая тема.",
)

private val feedbackCard = TheoryCard(
    id = "guide-feedback",
    title = "Звезда — твой отзыв",
    subtitle = "что непонятно — скажи",
    definition = "Звезда внизу открывает отзыв: оценки от 1 до 5 и комментарий. Всё по желанию, " +
        "и каждый отзыв автор читает.\n" +
        "Отзыв уходит, когда листаешь дальше или сворачиваешь приложение. До этого его можно поправить: " +
        "нажми на звезду ещё раз.\n" +
        "Без интернета отзыв не пропадёт: он подождёт в очереди и уйдёт, когда появится сеть.",
)

private val findingCard = TheoryCard(
    id = "guide-finding",
    title = "Найти и вернуться",
    subtitle = "поиск, домик и меню «⋮»",
    definition = "• \"Продолжить\" на главном открывает место, где ты остановился.\n" +
        "• \"Найти в курсе\" внизу главного ищет по всем карточкам.\n" +
        "• Домик в шапке сразу возвращает на главный.\n" +
        "• Когда на телефоне включена тёмная тема, на главном появляется луна: там выбирают её цвета.",
)

private fun resetCard(hasLessons: Boolean) = TheoryCard(
    id = "guide-reset",
    title = "Пройти заново",
    subtitle = "сброс — от темы до всего курса",
    definition = "Прочитанное можно сбросить и пройти ещё раз:\n" +
        "• одну тему — \"⋮\" на её первой странице;\n" +
        "• раздел — \"⋮\" в списке его тем;\n" +
        "• всё сразу — значок ↺ в шапке списка разделов.\n" +
        (if (hasLessons) "В уроках так же: урок, модуль, все уроки.\n" else "") +
        "Перед сбросом приложение спросит. Забудутся прочитанное, место, где остановился, и твои оценки. " +
        "Отправленные отзывы останутся у автора.",
)

private fun updatesCard(libraries: List<Guide.Library>) = TheoryCard(
    id = "guide-updates",
    title = "Обновления и версии",
    subtitle = "тап по номеру версии на главном",
    definition = "Приложение само проверяет, нет ли новой версии, когда его открываешь. Проверить сразу — " +
        "нажми на номер версии под названием курса.\n" +
        "Примеры курса собраны с:\n" +
        libraries.joinToString("\n") { "• ${it.name} ${it.version}" },
)
