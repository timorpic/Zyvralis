# TASK.md — 当前任务与交接

## Current task

- **Task**: hopLink P1-01 项目初始化 + P1-02/P1-03 Phase 1 工程骨架；依赖升级到最新稳定组合。
- **Status**: IN_PROGRESS
- **Git branch**: `main`，已提交 `6d7c4a1` 并推送到 `https://cnb.cool/swiseus/hopLink.git`；cnb 构建已触发。
- **Goal and acceptance criteria**:
  - 使用 cnb 模板初始化仓库文档，填入已确认事实。
  - 建立可编译的 Gradle/Kotlin/Compose 工程：设计系统、五 Tab 导航、各页面真实骨架。
  - 验收：cnb 流水线 `assembleDebug` 通过并产出 APK；无本机构建。

## Completed

- Gradle 工程骨架已建立：AGP 9.5.3 / Kotlin 2.5.0 / Gradle 9.9.3 / Compose BOM 2026.12.00，版本目录经 Maven POM 校验。
- Baby Blue Design Tokens、深浅色主题、通用卡片/页面组件已建立。
- 五 Tab 导航与页面骨架已建立，首页不放实时流量；Hilt 应用类、DataStore 模块、VpnService 类骨架已建立。
- `.cnb.yml` 已配置 push 触发：SDK 检查、单元测试、assembleDebug、APK 收集。
- 已按 critic 审阅修复：gradlew classpath 路径、AndroidX 属性、Compose Color 单元测试断言、滚动容器、缺失 ProGuard 文件、构建镜像改为已核实的 `cimg/android:2026.11.4-ndk`。
- `DesignTokenTest` 已加入，校验 Baby Blue 十级色板。
- 从 https://cnb.cool/swiseus/repository-template 拉取模板并放入项目根目录（不含模板 .git）。
- 建立本地 git 仓库（未提交、未推送）。
- 补全 MEMORY.md、DESIGN.md、ROADMAP.md、TODO.md、TASK.md。
- 核对依赖版本：AGP 9.5.3、Kotlin 2.5.0、Compose BOM 2026.12.00、Navigation 2.10.2、Hilt 2.61、OkHttp 5.5.1、mihomo v1.19.34。

## Pending

- Phase 2 起的内核与 VPN 集成。

## Key files and uncommitted changes

- 模板文档：AGENTS.md、CLAUDE.md、docs/*、.claude/settings.json。
- 项目文档：MEMORY.md、DESIGN.md、ROADMAP.md、TODO.md、TASK.md、README.md。
- 设计参考：desi.png（仅参考，首页流量卡片不采用）。

## Verification log

- 本机无 JDK/Android SDK；按全局规则不在本机构建。
- cnb 构建 `cnb-1uc-1k8veijb2`（commit `9c347ee`）：`testDebugUnitTest` 与 `assembleDebug` 均 BUILD SUCCESSFUL，产出 `artifacts/hoplink-debug.apk`，大小 22M。
- 静态检查：所有 Android 资源 XML 解析通过；`.cnb.yml` YAML 解析通过；`libs.versions.toml` TOML 解析通过，全部 `libs.*` 别名可解析；Kotlin 文件括号配对通过；Gradle wrapper jar SHA-256 与官方 9.9.3 校验值一致。
- critic 审阅发现并已修复 3 个流水线阻断问题；构建镜像 tag 通过 Docker Hub/Registry 元数据核实存在，Java 21/Gradle/SDK 环境变量已确认。
- 依赖 POM 存在性已通过 Maven/Google 仓库 HTTP 校验。
- 依赖版本来自 Maven 元数据实查（2026-12-04）。
- 构建验证待 cnb 流水线完成后补充实际结果。

## Blockers and risks

- cnb 流水线构建 mihomo AAR 需要 Go 工具链与 Android NDK，镜像与缓存策略待验证。
- 本地 `~/.config/git/cnb-credentials` 存有 cnb.cool 凭据，但 `~/.config/cnb/token` 调用 OpenAPI 返回未登录（token 失效），无法通过 API 创建仓库。
- 首次 cnb 构建失败：SDK 目录被缓存卷覆盖导致 `sdkmanager` 不存在；已移除挂载并推送修复 `ca7327a`。第二次构建在插件解析阶段失败：Kotlin 2.5.0 序列化插件标记无法从构建环境仓库解析，已将 Kotlin 固定为 2.4.21 并推送 `1ad6d1b`，第三次构建在依赖解析阶段失败：Maven Central 对构建出口返回 429，已加入腾讯云 Maven 镜像并推送 `2949ae0`，第四次构建因 Hilt 2.61 要求 AGP 9 而失败；按用户要求将 AGP 升级到 9.5.3、Gradle 9.9.3、Kotlin 2.5.0、Hilt 2.61，并将产品与包名改为 hopLink（`5d0d66a` 后追加重命名），第五次构建因 `compileSdkMinor` 类型错误失败，已修正为 Int（`871823a`）。第六次构建在 Hilt KSP 阶段失败：Hilt 2.61 编译器的 kotlin-metadata-jvm 只支持到 2.4 元数据，已显式加入 `kotlin-metadata-jvm:2.5.0`（`9c347ee`），第七次构建（`9c347ee`）成功：单元测试通过，`assembleDebug` 通过，产出 22MB Debug APK。

## Next step (handoff)

- Phase 1 已完成验收（cnb 构建通过并产出 APK）；下一步进入 Phase 2：构建 mihomo AAR、实现 VpnService 与 External Controller 通信。
