package com.c332030.ctool4j.gradle.buildsrc.util

import com.c332030.ctool4j.gradle.buildsrc.constant.DEFAULT_JDK_VERSION
import com.c332030.ctool4j.gradle.buildsrc.constant.JDK8
import com.c332030.ctool4j.gradle.buildsrc.constant.JDK_VERSION
import org.gradle.api.Project

/**
 * <p>
 * Description: CGradleConfigUtils
 * </p>
 *
 * 构建配置读取工具。
 *
 * @author c332030
 * @since 2026/9/26
 */

/**
 * 读取构建配置：系统属性 > 环境变量 > `gradle.properties`。
 *
 * **只用于与解析源无关的取值**（凭据、Nexus 地址、`JDK_VERSION` 等）。依赖源地址 `MAVEN_CENTRAL`
 * 用 [getGradlePluginProperty] 读（单源在根 `gradle.properties`）；`GRADLE_PLUGIN_MIRROR` 只服务
 * 插件解析面，静态声明在 `buildSrc/build.gradle.kts`，不经本函数读取。
 */
fun Project.getConfigValue(key: String): String? {
    return providers.systemProperty(key)
        .orElse(providers.environmentVariable(key))
        .orElse(providers.gradleProperty(key))
        .getOrNull()
}

/**
 * 读取依赖源配置：根 `gradle.properties`（单源）。
 *
 * 不手写「环境变量 / `-P`」这两档：Gradle 本就把它们叠在 `gradleProperty(...)` 之上（优先级更高），
 * 再补一遍只会长出第二份口径。
 */
fun Project.getGradlePluginProperty(key: String): String? {
    return providers.gradleProperty(key).getOrNull()
}

/** 读取必需的构建配置，缺失即失败 */
fun Project.getRequireConfigValue(key: String): String {
    return getConfigValue(key)
        ?: throw IllegalArgumentException("$key is required")
}

/**
 * JDK 档位，缺省 [DEFAULT_JDK_VERSION]。
 *
 * 刻意不读 JVM 的 `java.version` 系统属性——它恒等于构建机 JDK，会使"默认 jdk8"失效。
 */
fun Project.getJdkVersion(): Int {
    return getConfigValue(JDK_VERSION)
        ?.toIntOrNull()
        ?: DEFAULT_JDK_VERSION
}

/** 是否 jdk8 档位 */
fun Project.isJdk8(): Boolean {
    return JDK8 == getJdkVersion()
}
