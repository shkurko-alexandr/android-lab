package shkurko.lab.kit.updater

import java.security.MessageDigest

/** Сумма байтов — сверить с [java.io.File.sha256] в коде. */
internal fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
