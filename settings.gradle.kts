/**
 * JDK 工具链解析（Gradle 官方 foojay 解析器）。
 *
 * 本项目按档位需要不同 JDK（jdk8 档用 8、最新 LTS 档用 17+），而构建机往往只装一个 JDK：
 * 本机已装则直接探测到；缺失时才由 foojay 解析器下载到 `~/.gradle/jdks`。
 *
 * **CI 不走这条下载路径**：`.cnb.yml` 里需要低版本工具链的档位用 env `JDK_TOOLCHAIN_PKG`
 * 声明发行版包（8 档位即 `openjdk-8-jdk-headless`），由共用的 prepare stage 装到
 * `/usr/lib/jvm/java-8-openjdk-amd64`，再由工具链自动探测认到；下载一侧还固定了
 * `-Porg.gradle.java.installations.auto-download=false`。原因是本平台 runner 上**解 JDK 归档必失败**
 * （归档本身完好，tar 一路 `Cannot mkdir/open: Function not implemented`），Gradle 据此报
 * `Unpacked JDK archive does not contain a Java home`、配置期即失败且看不出真实原因
 * （详见 `.cnb.yml` 头注释）。故「自建下载 + 解包」的脚本路线同样走不通。本插件的价值因此
 * 收窄为「本机缺 JDK 时兜底」。
 *
 * 位置固定在 settings 脚本的**最前面**：Gradle 的 Kotlin DSL 规定 pluginManagement 一旦出现就必须是
 * 脚本里的第一个顶层块，而本块 `plugins` 又必须排在 pluginManagement 之前——两条约束对「谁是第一个块」
 * 互斥，同一份脚本里放不下。
 *
 * 故本脚本里不放 pluginManagement，本块的插件标记只从 `gradlePluginPortal()` 取；其余插件与依赖的解析源
 * 由 buildSrc 的 `buildscript { }` 与根 `build.gradle.kts` 注入的子工程 repositories 各自配置
 * （见 buildSrc/build.gradle.kts 头注释）。本项目用到的 `foojay-resolver-convention` 在 Portals 上，故不受影响。
 * 根 `gradle.properties` 与 `gradle/plugin-repositories.init.gradle.kts` 对**本块都不生效**：
 * 前者在 `plugins { }` 解析时还没有属性来源，后者由 `-I` 才加载、且它的 `beforeSettings` 晚于本块求值。
 */
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

/**
 * <p>
 * Description: ctool4j 构建入口
 * </p>
 *
 * 模块发现：递归查找含 build.gradle.kts 的目录，按扁平逻辑名（:ctool4j-xxx）注册。
 * 容器侧（javax / jakarta）**不按模块拆**：侧适配类合入同一模块、落在档位源目录
 * （`src/main/java-jdk8` 承 javax、`src/main/java-latest` 承 jakarta，见根 `build.gradle.kts`），故此处不做侧过滤。
 * 仍有一个「只有 javax 形态、无法在两档位共存」的模块，按白名单在非 jdk8 档位排除（见 javaxOnlyModuleNames）。
 * 档位取值：JDK_VERSION（系统属性 > 环境变量 > gradle.properties），默认 8；
 * 刻意不读 JVM 的 java.version 系统属性，否则默认档位会变成构建机 JDK。
 */

/**
 * 读取构建配置：系统属性 > 环境变量 > `gradle.properties`。
 *
 * settings 脚本**不能**引用 buildSrc 的 `getConfigValue`（settings 的构建早于 buildSrc 的类产出），
 * 故这里保留一份实现。它只服务 `JDK_VERSION` 这一个键，三档次序与 `CGradleConfigUtils.getConfigValue`
 * 一致（少一档会让 `gradle.properties` 里的 `JDK_VERSION` 静默失效：settings 按一档筛模块、根脚本按另一档取依赖）。
 * **解析源地址（`MAVEN_CENTRAL` / `GRADLE_PLUGIN_MIRROR`）不走这里**——它们单源在根 `gradle.properties`。
 */
fun getConfigValue(key: String): String? {
    return settings.providers.systemProperty(key)
        .orElse(settings.providers.environmentVariable(key))
        .orElse(settings.providers.gradleProperty(key))
        .getOrNull()
        ?.takeIf { it.isNotEmpty() }
}

/** jdk8 档位：启用 javax 侧 */
val jdkVersion = (getConfigValue("JDK_VERSION") ?: "8").toInt()
val isJdk8 = 8 == jdkVersion

/**
 * javax 专属模块白名单（仅在 jdk8 档位纳入）。
 *
 * 适用于「底层技术栈只有 javax 形态、根本没有 jakarta 版本」的模块——
 * 这类模块无法靠 `-javax` / `-jakarta` 后缀区分（加了后缀会改掉 jdk8 档位既有的 artifact 坐标，
 * 违反"jdk8 档位产物零变化"的原则），故在此按名单在非 jdk8 档位排除。
 *
 * `ctool4j-doc-openapi2`：基于 Springfox（OpenAPI2），而 Springfox 早已停更于 Spring 5 / javax 时代，
 * 不存在支持 jakarta 的版本（knife4j 的 OpenAPI3 是另一套 API，非本模块的替代实现）。
 * 与容器适配模块不同：它的 javax 依赖是**第三方库**给的，无法靠自身换源码目录切到 jakarta，
 * 故仍需要模块级排除。
 */
val javaxOnlyModuleNames = setOf(
    "ctool4j-doc-openapi2"
)

/**
 * jdk8 档位专属模块白名单（仅在 jdk8 档位纳入）。
 *
 * `ctool4j-mybatis-33` / `-34`：MP 3.3.x / 3.4.x 只有 `extension.service` 包名，
 * 而 `ctool4j-mybatis-base` 在最新 LTS 档出的是 `spring.service` 包名侧（只对 3.5.17+ 成立），
 * 两者不同侧、无从共存。故这两个模块只在 jdk8 档位参与构建（该档位的适配 jar 正是
 * `extension.service` 侧，与 3.3.x / 3.4.x / 3.5.16 同侧）。
 */
val jdk8OnlyModuleNames = setOf(
    "ctool4j-mybatis-33",
    "ctool4j-mybatis-34"
)

println("ctool4j settings: jdkVersion=$jdkVersion, containerSide=${if (isJdk8) "javax" else "jakarta"}")

rootProject.name = "ctool4j"

/**
 * 构建产物目录与非模块目录，不参与模块发现。
 *
 * **必须剪枝而不是只做候选过滤**：`walk()` 是"枚举全树再筛"，产物目录（`target`、`target-8`、
 * `build`、`build-8`）里的成千上万个产物文件照样会被读入——它们每次构建都在变，
 * 既拖慢配置，又让配置缓存条目次次失效（Gradle 把这些读取记为配置期输入）。
 *
 * `target` / `build` 按**前缀**排除：产物目录名带档位后缀（jdk8 → `target-8`/`build-8`），
 * 精确名集合匹配不到它们——这是上一版 `"target*"` 写在 `setOf` 里形同虚设的根因。
 *
 * `src` 也剪掉：源码树里不会有 Gradle 模块，逐目录做 `build.gradle.kts` 存在性检查同样是配置期输入，
 * 新增一个包目录就会让配置缓存失效。
 */
val ignoredDirPrefixes = listOf(".", "target", "build")
val ignoredDirNames = setOf("buildSrc", "tmp", "gradle", "doc", "script", "agent", "src")

fun isIgnoredDir(dir: File): Boolean {
    // 根目录必须放行：它的 `name` 为空串（`File(".")` 的路径里没有末级名字），按"空名即忽略"判会把整棵树剪掉、
    // 模块一个都发现不了。判据用路径相等——根目录的 path 就是 `file(".").path` 本身。
    if (dir.path == rootDirPath) {
        return false
    }

    val name = dir.name
    return name.isEmpty() || ignoredDirNames.contains(name) || ignoredDirPrefixes.any { name.startsWith(it) }
}

/** 根目录路径：`File(".")` 展开后的形态，用于在 `isIgnoredDir` 里认出根目录 */
val rootDirPath = file(".").path

val baseDir = file(".")
baseDir.walkTopDown()
    .onEnter { !isIgnoredDir(it) }
    .filter { dir ->
        dir.isDirectory
                && !file("${dir.absolutePath}/settings.gradle.kts").exists()
                && file("${dir.absolutePath}/build.gradle.kts").exists()
    }
    .forEach { moduleDir ->

        val moduleName = moduleDir.name

        // 容器侧不按模块拆（含 javax/jakarta 源码目录的模块按档位选源目录），
        // 只有「无 jakarta 形态的 javax 专属模块」与「只在 jdk8 档位成立的版本模块」需要按档位排除
        if (!isJdk8 && (moduleName in javaxOnlyModuleNames || moduleName in jdk8OnlyModuleNames)) {
            return@forEach
        }

        val logicalModuleName = ":$moduleName"
        include(logicalModuleName)
        project(logicalModuleName).projectDir = moduleDir

    }
