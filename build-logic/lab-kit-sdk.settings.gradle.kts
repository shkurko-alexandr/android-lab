// Android Studio пишет local.properties только в открытую папку курса, а lab-kit — отдельная сборка и ищет SDK
// в своём файле. Файла нет — создаём его с sdk.dir курса. SDK задан через ANDROID_HOME — файлы не нужны.
val labKitProperties = settingsDir.resolve("../lab-kit/local.properties")
val courseProperties = settingsDir.resolve("local.properties")
if (!labKitProperties.exists() && courseProperties.exists()) {
    courseProperties.readLines().firstOrNull { it.startsWith("sdk.dir=") }
        ?.let { labKitProperties.writeText("$it\n") }
}
