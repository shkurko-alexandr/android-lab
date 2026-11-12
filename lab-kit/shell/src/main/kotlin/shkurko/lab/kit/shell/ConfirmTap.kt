package shkurko.lab.kit.shell

/**
 * Действие по двойному нажатию: первое только взводит ([tap] — false, экран просит нажать ещё раз), второе в
 * пределах [windowMs] срабатывает ([tap] — true). Опоздал — второе нажатие снова считается первым.
 */
class ConfirmTap(private val windowMs: Long = 2_000, private val now: () -> Long = System::currentTimeMillis) {
    private var armedAt: Long? = null

    fun tap(): Boolean {
        val time = now()
        val armed = armedAt
        return if (armed != null && time - armed <= windowMs) {
            armedAt = null
            true
        } else {
            armedAt = time
            false
        }
    }
}
