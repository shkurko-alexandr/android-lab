package shkurko.lab.kit.updater

/**
 * Когда проверять и считать ли сборку новой — без Android, проверяется unit-тестами (UpdatePolicyTest).
 */
internal object UpdatePolicy {
    /** На старте приложения проверяем не чаще раза в час — чтобы не дёргать Диск при каждом открытии. */
    const val CHECK_INTERVAL_MS = 60 * 60 * 1000L

    /** Пора ли проверять: вручную (тап по версии) — всегда, на старте — если с прошлой проверки прошёл час. */
    fun shouldCheck(nowMs: Long, lastCheckMs: Long, manual: Boolean): Boolean =
        manual || nowMs - lastCheckMs >= CHECK_INTERVAL_MS

    /**
     * Считать ли проверку состоявшейся (откладывает следующую на час): только если сервер ответил —
     * обновление есть или его нет. Нет сети, нет папки, битое описание — на следующем старте проверим снова.
     */
    fun countsAsCheck(result: UpdateState): Boolean =
        result is UpdateState.UpToDate || result is UpdateState.Available

    /**
     * Новее ли выложенная сборка, чем установленная: по времени сборки, строго больше.
     * Сборка по кабелю может быть свежее выложенной — тогда «обновиться» назад не предлагаем.
     */
    fun isNewer(remote: UpdateMeta, localBuildTime: Long): Boolean = remote.buildTime > localBuildTime

    /** Имя файла метаданных для курса и типа сборки: compose-lab-latest-debug.update. */
    fun metaName(course: String, debug: Boolean) = "$course-lab-latest" + (if (debug) "-debug" else "") + ".update"
}
