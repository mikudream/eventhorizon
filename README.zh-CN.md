![eventhorizon 图标](app/src/main/ic_launcher-playstore.png)

# eventhorizon（简体中文汉化版）

eventhorizon 是一款面向**合法自有** Meta Quest 设备的 Android Root 工具。
它为已 Root 或已解锁 Bootloader 的头显提供设备所有者级别的维护、诊断、研究与系统管理能力。

## 功能

- 兼容设备的开机自动 Root
- 安全的 Root 调整项与自定义 LED 颜色选择
- 内置终端，可执行 Root 命令
- 针对受影响 Root 环境的双击透视修复
- 断网开关与 Root 域名拦截
- 带 Root 权限的无线 ADB
- Frida Server 支持
- Frida OCMS 最低系统版本绕过脚本
- 基于运行时 Horizon OS SDK 伪装的 OCMS 最低版本绕过开关
- Magisk Zygisk 开关修复
- Horizon Feed 与社交面板拦截
- 用于启用 MTP 的 USB 通知拦截
- 关闭 Meta 遥测
- VR 应用免手柄启动开关
- 让旧固件头显兼容较新游戏的开关
- 受限网络环境下的开机卡死缓解
- 系统更新监控，可取消待执行的 update-engine 操作
- Dogfood 与 ShellDebug 流程所需的构建类型伪装
- CPU 监控、最低频率控制与调速器选择
- GPU 监控与最低/最高频率控制
- 应用管理器，支持安装、启动与 Dogfood Hub 控制
- 阻止 Meta 默认应用被自动安装

## 安装

从项目的 Releases 页面下载最新 APK，侧载到兼容的头显上。按提示授予 Root 权限；
大多数功能需要 Root 或已解锁 Bootloader 的环境。

## Frida

仓库在 `frida/` 目录下包含 Frida Server 以及由主机加载的 Frida 脚本。
在应用内启动 Frida Server，然后在主机上用 Frida CLI 加载脚本。

OCMS 最低版本绕过脚本见 [frida/README.md](frida/README.md)。

## 法律声明

本项目是独立的逆向工程工作，目的仅限于与**合法获得**的 Meta Quest 硬件与软件实现互操作。
根据加州《统一商业秘密法》，单独的逆向工程或独立推导不构成"不正当手段"
（California Civil Code § 3426.1(a)）。美国版权法同样允许在为实现互操作所必需时，
对合法获得的计算机程序进行符合条件的逆向工程（17 U.S.C. § 1201(f)）。

维护者的立场是：本项目不违反 § 1201。理由在于它是一套独立编写的程序，
其目的在于与 Quest 软件交换信息并使用该软件交换的信息；它仅识别并实现互操作所必需的协议要素；
它不复制也不分发 Meta 受版权保护的代码。§ 1201(f)(1) 允许合法获得使用权的个人进行必要的识别与分析，
§ 1201(f)(2) 允许采取实现互操作所必需的手段，§ 1201(f)(3) 允许仅为实现互操作而共享由此获得的信息与手段，
前提是相关行为不构成侵权且在其他方面合法。

本声明不构成法律意见，也不授权违反合同、侵犯版权、未经授权访问、超出适用法定例外的规避行为，
或任何其他违法行为。用户有责任确保其使用符合所有适用法律与协议。

本项目与 Meta Platforms, Inc. 及其关联公司无隶属关系，也未获其认可。
Meta、Meta Quest、Quest Link 及其他产品名称或商标归各自所有者所有。
在法律允许的最大范围内，本软件按"原样"提供，不附带任何明示或暗示的担保。
本项目的版权持有人、维护者、贡献者以及任何参与创建、发布、分发或记录本软件的个人或实体，
对因使用或误用本软件而产生的任何损害、损失、索赔或其他后果不承担任何责任。

## 致谢

- [zhuowei/cheese-app](https://github.com/zhuowei/cheese-app)：应用的大部分代码
- [scottyab/rootbeer](https://github.com/scottyab/rootbeer)：Root 检测
- [zhuowei/cheese](https://github.com/zhuowei/cheese)：漏洞利用后端
- Project Zero：adrenaline
- m-y-mo：`adreno_user`
- Mesa：Freedreno
- Longterm Security：shellcode
- topjohnwu 与 Magisk 开发者：Magisk
- FreeXR Discord 的 Rosie 与 Mandi：补充拦截列表
