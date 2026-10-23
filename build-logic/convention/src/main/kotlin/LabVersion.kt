import com.android.build.api.dsl.ApplicationDefaultConfig

/** Версия приложения semver 0.MINOR.PATCH; versionCode растёт вместе с ней: 0.10.2 → 1002. */
fun ApplicationDefaultConfig.labVersion(version: String) {
    versionName = version
    versionCode = version.split(".").map(String::toInt).let { (major, minor, patch) ->
        major * 10_000 + minor * 100 + patch
    }
}
