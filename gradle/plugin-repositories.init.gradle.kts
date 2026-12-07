/**
 * <p>
 * Description: plugin-repositories
 * </p>
 *
 * 插件与构建脚本的解析仓库（`pluginManagement { repositories { ... } }` 的等价配置）。
 *
 * 引入方式（实跑修正）：`gradle.properties` 里写 `org.gradle.init.script=...` **不生效**——
 * 它不是 Gradle 认识的属性，`--info` 日志里查不到本脚本被加载的任何痕迹，脚本从头到尾没执行过
 * （此前"由 gradle.properties 的 org.gradle.init.script 引入"的说法是错的）。
 * 真正能让 init 脚本自动生效的位置只有：
 *   - `-I/--init-script` 命令行参数（CI 脚本与 IDE 导入都得跟着改，不接受）；
 *   - `~/.gradle/init.d/`（构建机上放，不进仓库，且依赖本机环境）；
 *   - `GRADLE_USER_HOME/init.gradle.kts`（同上）。
 * 三者要么改调用方、要么落在机器上，都不满足「`sh gradlew build` 原样可用」。
 * 故本仓库的实际生效路径是：**不在 settings 里放 `pluginManagement`**，插件解析仓库由
 * `buildSrc/build.gradle.kts` 的 `buildscript { }` 与各子工程的 `repositories { }` 各自硬配置
 * （见该文件头注释）。settings 自身的插件标记（foojay）只走 `gradlePluginPortal()`，不经镜像。
 * 本文件保留为「想用 `-I` 显式引入时的等价配置」，并在下面写成语法可编译的形态。
 *
 * 为什么不是写在 `settings.gradle.kts` 里（与工具链解析器互斥）：
 *   - foojay 工具链解析器是 settings 的 `plugins { ... }` 插件，Gradle 要求它排在脚本最前面；
 *   - 而 `pluginManagement` 一旦出现就必须是脚本里的**第一个顶层块**，`plugins` 写在它前面会直接报
 *     `Unexpected plugins block found. plugins cannot appear before pluginManagement`；
 *   - `plugins` 改排到 `pluginManagement` 之后同样不行：脚本的编译依赖被 `plugins` 切成两段，
 *     `pluginManagement` 里的构建代码当场 `Unresolved reference`（本文件里那条在 settings 脚本上下文中
 *     即属此类，实跑证伪）。
 * 两条路都走不通，故 settings 里不放 `pluginManagement`。
 *
 * 仓库次序：镜像**必须排在 `gradlePluginPortal()` 之前**（门槛是「镜像命不命中」而不是「门户能不能连」：
 * 门户的 `/m2` 是 303 到 `repo.maven.apache.org` 的跳板，镜像排在后面等于没配）。
 *
 * 取值：本脚本里的地址**就地写死**，不读 `gradle.properties`——`beforeSettings` 阶段
 * `gradleProperty(...)` 读到的是没有项目属性源的空值（实跑：本处取到空、主构建阶段再取就有值），
 * 按 `gradle.properties` 的取值口径写在这里只会得到一个"看起来能配置、实际永远取默认"的假象。
 * 它与 `buildSrc/build.gradle.kts` 用的是**同一个镜像地址**；改镜像时两处同步。
 *
 * **`beforeSettings` 注册的仓库不参与 `plugins { }` 里插件标记的解析**：settings 脚本的 `plugins` 块在
 * `beforeSettings` 之前就已求值（实跑：本块注册后，settings 的 `pluginManagement` 仓库仍为空，
 * `foojay` 插件标记照旧走 `gradlePluginPortal()`）。故这里的仓库只服务 settings 之后的工程与插件解析，
 * settings 自己的插件标记仍由 `gradlePluginPortal()` 提供——本项目用的 foojay 在 Portals 上、不在镜像里。
 */

/** 插件镜像仓：与 `buildSrc/build.gradle.kts` 的 `https://maven.aliyun.com/repository/gradle-plugin` 同一地址 */
val pluginMirrorUrl = "https://maven.aliyun.com/repository/gradle-plugin"

beforeSettings {
    pluginManagement {
        repositories {
            maven { url = uri(pluginMirrorUrl) }
            gradlePluginPortal()
            mavenCentral()
        }
    }
}
