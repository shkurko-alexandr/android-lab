package shkurko.lab.kit.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CourseConfigTest {

    @Test
    fun fullConfigGivesBothFolders() {
        val config = CourseConfig.parse("""{"updates": {"release": "rel", "debug": "dbg"}}""")
        assertEquals(CourseConfig(CourseConfig.Updates(release = "rel", debug = "dbg")), config)
    }

    @Test
    fun emptyObjectIsValidConfigWithoutValues() {
        assertEquals(CourseConfig(), CourseConfig.parse("{}"))
    }

    @Test
    fun unknownKeysFromNewerConfigAreIgnored() {
        val config = CourseConfig.parse("""{"feedback": {"url": "x"}, "updates": {"release": "rel", "beta": "b"}}""")
        assertEquals("rel", config?.updates?.release)
    }

    @Test
    fun brokenOrWrongShapedTextGivesNull() {
        assertNull(CourseConfig.parse("<html>Войдите в аккаунт</html>"))
        assertNull(CourseConfig.parse("""{"updates": "rel"}"""))
    }

    @Test
    fun debugBuildTakesDebugFolderReleaseTakesRelease() {
        val config = CourseConfig(CourseConfig.Updates(release = "rel", debug = "dbg"))
        assertEquals("dbg", config.updateFolder(debug = true, builtIn = "old"))
        assertEquals("rel", config.updateFolder(debug = false, builtIn = "old"))
    }

    @Test
    fun withoutValueInConfigBuiltInFolderIsUsed() {
        assertEquals("old", null.updateFolder(debug = false, builtIn = "old"))
        assertEquals("old", CourseConfig().updateFolder(debug = true, builtIn = "old"))
        assertEquals("old", CourseConfig(CourseConfig.Updates(debug = " ")).updateFolder(debug = true, builtIn = "old"))
    }

    @Test
    fun noFolderAnywhereGivesNull() {
        assertNull(CourseConfig().updateFolder(debug = false, builtIn = ""))
    }
}
