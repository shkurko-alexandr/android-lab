package shkurko.lab.kit.config

/**
 * Папка курса на Google Диске, открытая всем на чтение. Ключи API не нужны:
 * - список файлов — публичная страница [listingUrl] (HTML), её разбирает [parseListing];
 * - файл — по [downloadUrl]. Для APK Диск сначала показывает «Virus scan warning»,
 *   `confirm=t` её пропускает — проверено curl, см. docs/setup/DEPLOY.md.
 * Формат страницы списка не документирован: если Google его поменяет, [parseListing] вернёт пустой список
 * и проверка обновлений скажет «не удалось проверить», а не упадёт. Тест — на сохранённом образце (DriveFolderTest).
 */
object DriveFolder {
    fun listingUrl(folderId: String) = "https://drive.google.com/embeddedfolderview?id=$folderId"

    fun downloadUrl(fileId: String) =
        "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=t"

    /** Имя файла → его id на Диске. */
    fun parseListing(html: String): Map<String, String> = entry.findAll(html).associate { match ->
        val (id, name) = match.destructured
        name.trim() to id
    }

    // <div class="flip-entry" id="entry-<id>" …> … <div class="flip-entry-title">имя</div>
    private val entry =
        Regex("""id="entry-([\w-]+)".*?class="flip-entry-title">([^<]+)<""", RegexOption.DOT_MATCHES_ALL)
}
