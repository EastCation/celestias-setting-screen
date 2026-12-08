# Celestia's Setting Screen

<p align="center">
  <img src="common/src/main/resources/assets/celestias_setting_screen/icon.png" width="128" alt="Celestia's Setting Screen logo">
</p>

<p align="center">
  面向 Minecraft <b>26.4</b> 的设置界面前置库，同时支持 <b>Fabric</b> 与 <b>NeoForge</b>。
</p>

## 模组定位：前置库（Library）

Celestia's Setting Screen 是一个**客户端前置库**，本身不添加物品、方块或玩法内容。它提供：

- 一套可复用的侧边栏设置界面外壳；
- 一个小型 `SettingsRegistry` 注册 API，让其他模组把自己的设置页接入同一套界面；
- 对原版 `OptionsScreen` 的接管，以及原版子页面（视频、声音、控制、语言……）的可选重绘；
- 检测到 Sodium / Iris 时自动生成的“高级图形选项”分类。

单独安装时，它会替换原版 Options 屏幕；作为前置安装时，所有依赖它的模组共用这套界面。Mod Menu 中会显示 **Library** 标记。

## 版本

| Minecraft | 模组版本 | 分支 |
| --- | --- | --- |
| 26.4 | 0.1.1 | `26.4` |
| 26.3 | 0.1.0 | `master` |

## 功能

- 侧边栏分类 + 分组标题 + 悬停提示，全部由 `SettingsRegistry` 驱动。
- 默认接管原版 Options，保留视频、声音、控制、语言、聊天、资源包、辅助功能、皮肤、遥测、在线选项与鸣谢入口。
- 原版子页面“原版 / 改版”切换，设置保存在 `config/celestias-setting-screen/config.json`。
- 检测到 Sodium 时自动提供“高级图形选项”页：原版视频三分类、Sodium 各设置页、IRIS 光影包界面，以及其他基于 Sodium 的模组页面。
- Sodium 内容以普通按钮和滑条重新渲染，不内嵌 Sodium 的控件树；Sodium 只通过反射读取。
- 可选的 Mod Menu 与 NeoForge 模组列表入口。
- Fabric 上未安装 Mod Menu 时，侧边栏会出现“模组”入口：列出已安装模组的图标、版本和简介，并提供打开 `mods/` 与 `config/` 文件夹的按钮；检测到 Mod Menu 后自动关闭，避免冲突。

## 安装

1. 安装 Minecraft 26.4 与对应加载器：Fabric Loader 0.20.1+ 或 NeoForge 26.4.0.0-beta+。
2. 安装 **Architectury API 22.1.7+**；Fabric 还需要 **Fabric API 0.169.2+26.4**。
3. 把 `CelestiasSettingScreen-fabric-0.1.1.jar` 或 `CelestiasSettingScreen-neoforge-0.1.1.jar` 放进 `mods/`。

依赖本库的模组会自动要求对应版本；不需要额外配置。

## 作为前置依赖

其他项目在编译期引用本库时，先执行 `gradle publishToMavenLocal`，然后依赖：

```groovy
compileOnly "cn.moerain:CelestiasSettingScreen-common:0.1.1"
```

运行时在 `fabric.mod.json` / `neoforge.mods.toml` 中声明：

```json
"depends": {
  "celestias_setting_screen": ">=0.1.1"
}
```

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

## 链接

- GitHub：https://github.com/EastCation/celestias-setting-screen
- 许可证：GPL-3.0
