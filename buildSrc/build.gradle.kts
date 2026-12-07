plugins {

    `kotlin-dsl`

}

/**
 * buildSrc 的 bootstrap 仓库：**镜像硬编码**，不从 `gradle.properties` 读。
 *
 * `buildSrc` 里的 `buildscript { }`（构建脚本自身的 classpath）与主脚本的 `repositories { }`
 * 是两处独立配置，两处都得有镜像，否则解析经 Portals 重定向到 repo.maven.apache.org 撞 429。
 *
 * 为什么这里硬编码（实跑结论，`/tmp/mini` 最小仓库复现）：
 *   - `providers.gradleProperty(...)` 在这里取到 **null**：buildSrc 是独立的 included build，
 *     `gradle.properties` 的 `BuildPropertyScope` 只覆盖主构建，读不到根 `gradle.properties` 的值；
 *   - `providers.systemProperty` / `environmentVariable` / `gradle.startParameter.projectProperties`
 *     同样取到 null（属性既没进系统属性、也没进 start parameter）；
 *   - 能取到值的只有 `rootDir.parentFile.resolve("gradle.properties")` 手工读文件——但那等于
 *     在构建脚本里再写一遍 properties 解析，比硬编码更难维护。
 * buildSrc 的仓库是**引导级**配置（它先于任何项目脚本编译），不随部署环境变化，硬编码是合理取舍。
 *
 * 次序：镜像在前、`gradlePluginPortal()` 兜底。镜像排最后等于没配——Portals 先命中就会
 * 把它重定向到被限流的那台源。
 */
buildscript {

    repositories {
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        gradlePluginPortal()
    }
}

/**
 * buildSrc 主源码的依赖仓库。
 *
 * 与上面的 `buildscript { }` 同一套镜像、同一层次序，**同样硬编码**，理由见上方
 * `buildscript { }` 的注释（本脚本取不到根 `gradle.properties` 的取值）。
 *
 * 末位的 `gradlePluginPortal()` / `mavenCentral()` 仅作兜底：镜像没覆盖到的坐标仍可解析，
 * 不要因为"反正走镜像"把兜底删掉。
 */
repositories {

    maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
    maven { url = uri("https://maven.aliyun.com/repository/public") }
    gradlePluginPortal()
    mavenCentral()

}
