package shkurko.lab.kit.designsystem.text

/**
 * «1 тема», «3 темы», «5 тем» — число со словом по правилам русского языка. Своя функция, а не ресурсы `plurals`:
 * тексты приложения — в коде, а правила проверяются обычным JVM-тестом без Context.
 */
fun plural(n: Int, one: String, few: String, many: String): String {
    val word = when {
        n % 100 in 11..14 -> many
        n % 10 == 1 -> one
        n % 10 in 2..4 -> few
        else -> many
    }
    return "$n $word"
}
