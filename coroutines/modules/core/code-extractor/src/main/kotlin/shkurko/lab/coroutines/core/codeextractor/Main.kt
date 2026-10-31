package shkurko.lab.coroutines.core.codeextractor

import java.io.File

/**
 * `main <исходники уроков> <папка assets>`: для каждого `XxxExperiments.kt` — код его опытов в
 * `code/<номер темы>/<id опыта>.kt`. Изучаемый код урока — рядом, в `Xxx.kt`. Путь читает приложение
 * (`ExperimentsScreen`), поэтому он — [assetPath].
 */
fun main(args: Array<String>) {
    val (sources, assets) = args.map(::File)
    assets.deleteRecursively()
    sources.walk().filter { it.name.endsWith(SUFFIX) }.forEach { file ->
        val source = file.readText()
        val topic = TOPIC_NUMBER.find(source)?.groupValues?.get(1)?.toInt() ?: return@forEach
        val studied = File(file.parentFile, file.name.removeSuffix(SUFFIX) + ".kt").takeIf { it.exists() }?.readText()
        ExperimentCode.forTopic(source, studied.orEmpty()).forEach { (id, code) ->
            File(assets, assetPath(topic, id)).apply { parentFile.mkdirs() }.writeText(code)
        }
    }
}

/** Где в assets код опыта [id] темы [topic]. */
fun assetPath(topic: Int, id: String) = "code/$topic/$id.kt"

private const val SUFFIX = "Experiments.kt"
private val TOPIC_NUMBER = Regex("""\bnumber = (\d+)""")
