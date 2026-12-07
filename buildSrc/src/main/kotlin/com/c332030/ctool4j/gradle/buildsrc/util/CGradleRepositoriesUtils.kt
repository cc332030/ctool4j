package com.c332030.ctool4j.gradle.buildsrc.util

import org.gradle.api.Project
import org.gradle.api.artifacts.dsl.RepositoryHandler

/**
 * <p>
 * Description: CGradleRepositoriesUtils
 * </p>
 *
 * 仓库配置：地址与凭据一律取自配置、不写死地址。
 * 次序：snapshot → release → 中央仓（`MAVEN_CENTRAL`，未配置时回落到 `mavenCentral()`）。
 * `MAVEN_CENTRAL` 单源在根 `gradle.properties`（`getGradlePluginProperty`），是**普通依赖**的中央仓。
 * `GRADLE_PLUGIN_MIRROR` 不出现在这里：它是**插件仓库**（含插件标记与插件本体），不承载普通依赖，
 * 当依赖源用只会给每次解析多打一轮空转；插件解析面静态声明在 `buildSrc/build.gradle.kts`，
 * settings 的插件标记只有 `gradlePluginPortal()` 一个源。
 * `NEXUS_*` 仍按 `getConfigValue` 的三档口径读。
 *
 * @author c332030
 * @since 2026/9/26
 */

/**
 * 依赖解析仓库：snapshot → release → central，一律走远端——**不配置 mavenLocal**。
 *
 * mavenLocal 会把 `~/.m2/repository` 纳入解析：本机 `mvn install` 的产物（含同名同版本的旧快照）会被就近取用，
 * 同一个提交在不同机器上解析到不同构件，**构建不可重现**；缺构件时还会静默回退到本地那份，掩盖远端源的问题。
 * 故本项目只认远端源，本地已装构件不参与构建。
 *
 * 需要以仓库坐标取本项目自身的构件时，改由 snapshot 源提供（`NEXUS_SNAPSHOT_URL` 本就在次序内）；
 * 本仓的模块间依赖走 Gradle 项目依赖，不受本取舍影响。
 */
fun RepositoryHandler.configureSharedRepositories(project: Project) {

    val nexusUsername = project.getConfigValue("NEXUS_USERNAME")
    val nexusPassword = project.getConfigValue("NEXUS_PASSWORD")

    val nexusSnapshotUrl = project.getConfigValue("NEXUS_SNAPSHOT_URL")
    if (!nexusSnapshotUrl.isNullOrEmpty()) {
        maven {
            url = project.uri(nexusSnapshotUrl)
            credentials {
                username = nexusUsername
                password = nexusPassword
            }
        }
    }

    val nexusReleaseUrl = project.getConfigValue("NEXUS_RELEASE_URL")
    if (!nexusReleaseUrl.isNullOrEmpty()) {
        maven {
            url = project.uri(nexusReleaseUrl)
            credentials {
                username = nexusUsername
                password = nexusPassword
            }
        }
    }

    mavenCentralFromConfig(project)

}

/**
 * 中央仓：`MAVEN_CENTRAL` 配了就指向它，没配就回落到 `mavenCentral()`。
 *
 * 回落是"没配也能取到依赖"这条语义的一部分：漏了它，`MAVEN_CENTRAL` 留空等于**没有中央仓**，
 * 解析直接失败而不是退到官方源。
 */
private fun RepositoryHandler.mavenCentralFromConfig(project: Project) {

    val mavenCentralUrl = project.getGradlePluginProperty("MAVEN_CENTRAL")
    if (mavenCentralUrl.isNullOrEmpty()) {
        mavenCentral()
        return
    }

    maven {
        url = project.uri(mavenCentralUrl)
    }

}
