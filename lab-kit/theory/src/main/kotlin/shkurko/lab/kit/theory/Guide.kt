package shkurko.lab.kit.theory

/**
 * Обучалка — карточки о самом приложении (docs/product/specs/guide.md). Общие — здесь, от курса — о чём он
 * ([about]), как устроен опыт ([experiment]; опытов нет — null) и версии библиотек ([libraries]).
 * Это не теория: прогресса и отзывов у карточек нет.
 */
class Guide(val about: TheoryCard, val libraries: List<Library>, val experiment: TheoryCard? = null) {
    val cards: List<TheoryCard> =
        listOfNotNull(about, pagingCard, experiment, feedbackCard, findingCard, updatesCard(libraries))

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
        "• свайп и стрелки внизу делают то же самое.\n" +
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
        "• Чтобы пройти тему заново, открой её начало и нажми \"⋮\" → \"Сбросить прогресс\".\n" +
        "• Когда на телефоне включена тёмная тема, на главном появляется луна: там выбирают её цвета.",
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
