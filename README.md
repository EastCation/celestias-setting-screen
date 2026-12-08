# Celestia's Setting Screen

面向 Minecraft **26.3** 的可复用设置界面，同时支持 **Fabric** 与 **NeoForge**。

它把原版 `OptionsScreen` 换成一个带侧边栏的界面，并提供一套小型注册 API，让其他模组把自己的设置页注册进来。原版设置子页面（视频、声音、控制、语言……）会被放进同一套外壳里，也可以一键切回原版外观。

## 功能

- 侧边栏分类 + 分组标题 + 悬停提示，全部由 `SettingsRegistry` 驱动。
- 默认接管原版 Options，保留视频、声音、控制、语言、聊天、资源包、辅助功能、皮肤、遥测、在线选项与鸣谢入口。
- 原版子页面“原版 / 改版”切换，设置保存在 `config/celestias-setting-screen/config.json`。
- 检测到 Sodium 时自动提供“高级图形选项”页：原版视频三分类、Sodium 各设置页、IRIS 光影包界面，以及其他基于 Sodium 的模组页面。
- Sodium 内容以普通按钮和滑条重新渲染，不内嵌 Sodium 的控件树；Sodium 只通过反射读取。
- 可选的 Mod Menu 与 NeoForge 模组列表入口。

## 安装

1. 安装对应加载器的 Minecraft 26.3、Architectury API。
2. Fabric 还需要 Fabric API。
3. 把 `CelestiasSettingScreen-fabric-0.1.0.jar` 或 `CelestiasSettingScreen-neoforge-0.1.0.jar` 放进 `mods/`。

## 给模组开发者

```java
SettingsRegistry.get().register(SettingsCategory.builder("example:main")
        .title("example.settings")
        .tooltip("example.settings.tooltip")
        .order(100)
        .content(content -> {
            content.section("example.settings.general");
            content.toggle("example.settings.enabled", ExampleConfig.enabled(), ExampleConfig::setEnabled);
            content.cycle("example.settings.mode", Mode.values(), ExampleConfig.mode(),
                    mode -> Component.translatable("example.settings.mode." + mode.name().toLowerCase()),
                    ExampleConfig::setMode);
        })
        .build());
```

在客户端初始化阶段调用一次即可。`content` 提供 `section`、`action`、`toggle`、`cycle`、`slider`、`line`、`custom`、`add` 等原语；`custom` 可以绘制预览图之类的自绘内容。

## 从源码构建

```powershell
$env:JAVA_HOME='<JDK 25 路径>'
gradle build
```

产物位于 `fabric/build/libs/` 与 `neoforge/build/libs/`。

其他项目如果要在编译期依赖本模组，可先执行 `gradle publishToMavenLocal`，再依赖 `cn.moerain:CelestiasSettingScreen-common:0.1.0`。

## 链接

- GitHub：https://github.com/EastCation/celestias-setting-screen
- 许可证：GPL-3.0
