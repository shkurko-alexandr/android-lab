package shkurko.lab.kit.updater

import java.io.File

/** Что происходит с обновлением: по состоянию [UpdateDialog] выбирает диалог. */
sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data object UpToDate : UpdateState

    data class Available(val meta: UpdateMeta, val apkId: String) : UpdateState

    data class Downloading(val percent: Int) : UpdateState

    data class Ready(val file: File) : UpdateState

    data class Failed(val message: String) : UpdateState
}
