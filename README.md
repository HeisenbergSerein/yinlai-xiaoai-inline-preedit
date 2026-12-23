<!-- 说明项目边界、启用方式、实现取舍与构建约定，不把设计目标写成实测结论。 -->
# 茵徕拼音

**解锁超级小爱输入法「拼音上框」。**

![版本](https://img.shields.io/badge/version-1.1.1-4169E1)
![Android](https://img.shields.io/badge/Android-10%2B-3DDC84)
![许可证](https://img.shields.io/badge/license-MITNC-7B61A8)

<!-- 接入真实 CI 后再添加构建状态，不预先声明构建通过。 -->

删掉白名单门槛，让拼音回到正在输入的地方。全键盘、九键、笔画均可上框（真机实测），跟随宿主原生组词；手写亦可上框，是否为宿主原有行为未确认，不计入模块效果。

茵徕拼音是面向超级小爱输入法的开源 LSPosed 模块。它沿用宿主原生的 composing 上框能力，不接管输入连接，不另造输入引擎。

## 看得见的变化

在支持 Android composing 协议的普通文本框中，启用模块并使用宿主拼音输入时，预期表现如下：

| 操作 | 预期效果 |
| --- | --- |
| 输入第一个拼音字母 | 字母进入编辑框的 composing 区域，并带下划线 |
| 九键 / 笔画输入 | 组词同样上框显示（真机实测），候选与提交沿用宿主原生逻辑 |
| 手写输入 | 亦可上框；是否为宿主原有行为未确认，不宣称为模块带来的效果 |
| 连续输入与中英混输 | 沿用宿主原生组合、候选与提交逻辑 |
| 按下退格 | 上框中的拼音随宿主处理更新 |
| 删除全部拼音 | composing 区域清空，不残留字母或下划线 |
| 拼音键面 | 字母小写显示，v 键面显示 ü；英文模式恢复 v，Shift 大写（真机实测） |
| 长按 v 键 | 拼音模式弹出 Ü / _ / ü，选中输入同字；英文模式恢复 V / _ / v（真机实测） |
| 拼音显示 | 输入框与候选栏拼音串中的 v 显示为 ü（如 bixü / bi'xü），只改显示，选词上屏不变；英文不变（真机实测） |

以上也是兼容性验收标准，不代表所有宿主版本与所有编辑框均已实测。自绘编辑器或未完整支持 Android composing 协议的应用，可能呈现不同效果。密码框、数字框和英文子类型应保留宿主原生行为，不能套用普通拼音输入框的显示预期。

## 原理与性能边界

**只在宿主主进程安装**：包名为 `com.xiaomi.type`，且 `processName == "com.xiaomi.type"` 时才进入安装逻辑；宿主子进程不安装。

1. 优先定位已知白名单字段 `Lcb2.o`，确认其静态 Set 特征，并校验字段声明类型与替换对象的类型契约。
2. 将符合契约的目标字段替换为 `AlwaysTrueSet.INSTANCE`，移除白名单门槛，而不是清空白名单。
3. 回读字段并比较**对象身份**，只有字段确实指向该单例才在当前宿主进程内确认替换成功；不向配置 App 上报。
4. 已知定位不存在或特征不符时，初始化阶段可以使用一次有限的特征扫描机会。
5. 扫描发现多命中、候选读取异常、类或字段不可判定、超时或超过数量限制时，不执行该次扫描的替换。

候选字段必须同时满足：

```java
Set.class.isAssignableFrom(field.getType())
        && field.getType().isAssignableFrom(AlwaysTrueSet.class)
```

因此 `Object`、`Collection`、`Iterable`、具体的 `HashSet` 以及其他不能接受 `AlwaysTrueSet` 的字段都会被拒绝，非静态字段也会被拒绝。字段声明类型不符合契约时不写入宿主。

已知定位是针对当前已知结构的快速规则，不额外扫描全 Dex 证明全局唯一。兜底扫描只面向无包名、非内部类、长度不超过 5 的已知混淆形态，并依赖 ClassLoader 内部结构；它不是跨版本兼容保证。

**每个宿主主进程生命周期内，完整特征扫描最多发起一次**；即使该次扫描失败、提前终止或超时，也不重新扫描。扫描最多枚举 8192 个类名、读取 64 个静态 Set 候选字段，采用约 **500ms 的单调时钟协作式预算**，快速失败，不重试轰炸。

### Unsafe 字段访问与非 SDK 风险

兜底扫描读取候选静态字段时，优先使用 `sun.misc.Unsafe.staticFieldBase()`、`staticFieldOffset()` 和 `getObject()` 读取字段，不调用未知候选类的 `Field.get(null)`，因此候选读取不会主动触发未知宿主类的 `<clinit>`。写入使用同一字段基址和偏移，通过 `putObjectVolatile()` 完成，并再次使用 Unsafe 回读对象身份。

如果 Unsafe 不可用，未知类扫描会在扫描开始前直接失败关闭，不改走可能触发未知类初始化的普通反射。已知的 `cb2.o` 定位属于宿主已使用的已知结构，可以在 Unsafe 不可用或访问失败时回落到普通反射。

`Unsafe` 属于非 SDK 依赖，不是 Android 承诺长期稳定的公开 API。不同 Android 版本、系统实现和访问限制可能使其不可用。访问、写入或回读校验失败时按 **fail-safe** 路径处理，不把失败当作成功，也不让相关异常传播导致宿主崩溃。写入尝试后无法完成身份回读时，诊断标记为“写入后状态未知”，不宣称字段未被修改。上述机制仍存在非 SDK API、宿主并发改写和运行时实现差异带来的残余风险，不能替代设备回归。

### 逐键路径与首次安装

**逐键路径零新增 Hook、零模块分配**：不 Hook `setComposingText()`，不在逐键处理链路添加轮询、计数、反射或诊断。宿主原有的 `contains()` 调用进入恒真实现，直接返回 `true`。

这不是“所有阶段零新增延迟”：

- `onPackageReady()` 可以尝试一次已知定位，并使用本进程唯一一次有限扫描机会。
- 宿主 `Application.onCreate()` 的基础方法返回后，可以再次尝试已知定位；仅在此前从未发起扫描时，才可能使用剩余的扫描机会。
- 首次 `onStartInput()` 只做最后一次**已知字段定位**，绝不进行完整 Dex 扫描。
- 反射、字段替换和回读验证仍有冷路径成本；界面只查询系统包元数据，不与宿主运行时 IPC。
- 总安装尝试不超过三次；已知字段的有限重试不等于允许重复完整扫描。
- 安装用的一次性 Hook 完成任务后即撤。若卸载失败，会保留句柄和 processed 保护；后续回调只透传原调用，不再安装、扫描或反复卸载。残留拦截器仍有一次保护判断的成本，不把它描述为完全不存在。

`AlwaysTrueSet` **只为已知宿主两处 `contains(editorInfo.packageName)` 门控设计**。它保留单元素外形，但恒真的包含判断、静默修改方法等并不满足通用 Set 契约。宿主若新增集合比较、复制、序列化或其他用法，必须重新回归，不能据此假定兼容。

## 安装与启用

### 前提

- Android 10 / API 29 或更新版本。
- 已安装并启用超级小爱输入法，包名为 `com.xiaomi.type`。
- 已安装支持 **libxposed API 101+** 的 LSPosed 环境。

### 三步启用

1. 安装模块 APK，在 LSPosed 中启用「茵徕拼音」，作用域仅勾选「超级小爱输入法」。
2. 在系统应用设置中**强行停止**超级小爱输入法，或重启手机。仅从最近任务划走通常不足以重启输入法进程。
3. 打开普通输入框输入拼音，确认字母直接上框并带下划线；九键、笔画同样可上框。再按下文验收矩阵检查其他输入场景。

返回模块界面，点击「刷新状态」，可重新检查本机宿主包、宿主版本及 LSPosed 管理器包的可见情况。打开页面和手动刷新只进行本地系统包元数据检查，不启动宿主，也不读取宿主运行时 Hook 状态。包状态区分已安装、明确未安装和查询未知；查询未知不会被文案断言为未安装。

**界面不能实时证明 Hook 已生效，以真机打字验证为准。** 包已安装、管理器可见或状态卡颜色正常，都不等于框架正在运行、模块已启用或字段替换成功。

如果「打开 LSPosed」无法启动管理器，请使用框架提供的通知、快捷方式或其他入口。部分安装方式没有独立的 `org.lsposed.manager` 启动入口；未查到该包也不能单独证明 LSPosed 不存在。

### 恢复默认行为

在 LSPosed 中禁用模块，随后强停并重新启动输入法，或重启手机。

模块不修改宿主 APK，也不写入永久白名单补丁；禁用后，新的宿主进程恢复原有行为。

## 兼容性

| 项目 | 要求与边界 |
| --- | --- |
| 超级小爱输入法 | 包名 `com.xiaomi.type`；具体版本以诊断页与实际输入表现核验 |
| 宿主进程 | 仅主进程 `com.xiaomi.type` 安装；子进程不安装 |
| 宿主版本矩阵 | 尚未列出逐版实测清单，不承诺所有版本兼容 |
| LSPosed | 支持 libxposed API 101+ 的环境；管理器包查询只反映系统包元数据 |
| Android | 最低 API 29，即 Android 10 |
| `targetSdk` | 36 |
| `compileSdk` | 37.2 |
| 莫奈取色 | Android 12 / API 31 起启用；关闭或系统不支持时使用固定品牌色 |
| 大屏 | 内容最大宽度和双列阈值以 840dp 为设计目标；实际布局受 Insets、列表内边距和窗口约束影响 |
| 返回手势 | 单屏不拦截返回，保留系统预测性返回行为 |

宿主升级可能改变混淆名称、字段结构或集合用法。未找到白名单、定位不唯一、类型契约不符或扫描不确定时，模块可能不执行替换；本地包检查无法识别或确认这些宿主进程内的结果。

### 密码 / 英文验收矩阵

代码不增加逐键 Hook，也不实现密码保护、英文输入保护或编辑逻辑。模块只移除已知白名单门槛，以下项目必须逐项真机验收；未实测不宣称通过。

| 场景 | 验收操作 | 预期行为 | 验收状态 |
| --- | --- | --- | --- |
| 密码框 | 在应用或系统密码框中输入、退格与提交 | 观察宿主和编辑器的原生处理，确认模块没有额外强制拼音上框或改变敏感文本呈现 | 待逐设备、逐宿主版本验收 |
| 数字框 | 在整数、小数或其他数字输入框中输入与删除 | 观察宿主原生数字输入行为，确认没有被模块强制引入拼音 composing | 待逐设备、逐宿主版本验收 |
| 英文子类型 | 切换英文子类型，输入、选择候选并提交 | 观察宿主原生英文组合、候选与提交行为，确认没有被模块强制套用拼音上框 | 待逐设备、逐宿主版本验收 |
| 中英混输 | 在普通文本框交替输入拼音、英文与符号 | 观察宿主原生组合、候选、切换和提交边界，确认没有重复提交或异常残留 | 待逐设备、逐宿主版本验收 |
| 退格 | 在拼音组合过程中连续退格 | 观察上框内容是否随宿主原生删除逻辑更新，确认没有额外吞键或重复删除 | 待逐设备、逐宿主版本验收 |
| 删空 | 删除当前全部拼音，再重新输入 | 观察 composing 区域是否按宿主原生逻辑清空并能重新输入 | 待逐设备、逐宿主版本验收 |
| 首字母即显 | 在普通文本框使用拼音子类型输入首个字母 | 观察已解除门槛的宿主原生 composing 是否使首字母直接上框并带下划线 | 待逐设备、逐宿主版本验收 |

记录设备、Android / HyperOS、宿主版本、编辑器应用和输入字段类型；必要时与禁用模块并重启宿主后的原生表现对照。普通文本框的结果不能代替密码框、数字框或英文子类型的验收。

## 无后台设计

配置 App 采用**用户点图标才启动、退出即净**的设计。宿主进程不会唤醒配置进程，模块运行不依赖配置界面保持打开。

- **零唤醒本地检查**：仅在用户打开 App 或手动刷新时查询系统包元数据，不与宿主运行时 IPC，不通过查询启动宿主或配置进程。
- **无后台组件或保活机制**：无 `Service`、前台服务、`WorkManager`、`AlarmManager`、`WakeLock`、`BOOT_COMPLETED`、`JobScheduler`、静态 Receiver 或常驻通知。
- **零自动初始化入口**：Manifest 已移除传递依赖带入的 `androidx.startup.InitializationProvider` 与 `androidx.profileinstaller.ProfileInstallReceiver`。不依赖这些组件在后台自动初始化或接收安装通知；业务初始化集中在用户启动的 App 生命周期中。
- **Hook 安装即撤**：安装用的一次性 Hook 完成任务后撤销；卸载异常时仅保留透传保护，不继续执行安装工作。
- **无自建常驻工作线程、轮询或心跳**：无广播接收器、无自定义 Application；不以线程或定时任务保活。
- **退出即净**：不因退出界面留下常驻后台任务，也不自行重启。Android 是否暂时保留缓存进程由系统决定，不把退出页面等同于系统必定立即回收进程。

宿主中的运行时字段替换随宿主进程存在，配置 App 无需陪同常驻。

### 真机验证步骤

以下是待执行的验收方法，不是已经完成所有设备验证的结论：

1. **重启后查进程**：启用模块后重启设备，不点击配置 App 图标。查看系统进程列表或使用 `adb shell ps -A`，确认没有 `io.github.heisenbergserein.yinlaixiaoaiinlinepreedit` 配置进程。可以正常唤出输入法并打字，再次检查配置进程没有被宿主拉起；不要把 `com.xiaomi.type` 宿主进程误认为配置进程。
2. **检查电池页**：在不打开配置 App 的观察窗口内，查看系统电池与应用后台活动记录，核验无本 App 的后台唤醒或自动启动记录。若系统页面不提供对应数据，应标记“无法由该页面验证”，不能仅凭显示 0% 耗电就宣称零唤醒。
3. **打开后退出**：主动点图标打开 App，检查本地状态和设置，再退出。确认没有前台服务、常驻通知或持续后台工作；系统保留的缓存进程不等于模块主动保活。
4. **强停后不自启**：在系统设置中强行停止配置 App，确认进程消失。随后正常使用输入法、锁屏和解锁并观察进程与电池记录，确认配置 App 不会自行启动，直到用户再次主动打开。
5. 保存设备型号、系统版本、模块构建和观察时长；任何自动拉起、持续任务或唤醒异常都应作为回归问题记录，不能用设计说明替代实测。

## 诊断与反馈

界面展示：

- 本机宿主安装与版本信息；
- LSPosed 管理器包的本地可见情况；
- 本地检查结果与诊断说明；

这些信息不包含宿主实时 Hook 结果，也不存在最近一次宿主上报时间。包查询结果为未知时不会断言包未安装；管理器安装方式、系统包可见性和实际框架状态需要分别判断。



提交反馈时建议附上 Android / HyperOS、宿主、LSPosed 与模块版本、本地检查说明、所用输入框类型及可复现输入步骤。诊断值支持长按选择复制；不要附带个人输入内容或其他敏感信息。

## 隐私与安全

- **零权限**：最终合并 Manifest 不应声明 `<uses-permission>`，发布时须检查合并结果。
- **零联网**：不包含联网请求、远程配置、广告或统计。
- **不收集输入内容**：UI 与 Hook 诊断不读取编辑框文本。
- **最小作用域**：Hook 只安装在超级小爱输入法主进程；配置界面只进行本地环境检查和外观设置，不接收宿主状态上报。
- **不确定就停止**：扫描不完整、多命中、类型契约不符或不可判定时不进入替换。
- **禁用即可恢复**：禁用并重启宿主进程后，不保留运行时替换。

Manifest 的 `<queries>` 仅用于包可见性查询，不是权限。AndroidX 自动注入的动态接收器权限在 Manifest 合并时移除。

1.0.3 起删除公平内存接收器与自定义 Application：TRIM 零收益、KILL 重复同步写盘、导出接收器无发送方校验，按零后台极简口径整体移除；设置只在用户打开界面期间初始化与落盘，进程不存在时无任何广播调度。

「在 GitHub 查看源码」把公开链接交给外部浏览器或处理应用；外部应用可能联网，模块自身不发起网络连接。

## 界面与优化清单

- 默认 **Material 3（雾海蓝）**，莫奈取色可手动开启，深浅色跟随系统。
- `UiSettingsStore` 是唯一设置状态源；交互把变更函数交给 Store，Store 始终基于最新 StateFlow 状态计算新值，再使用 SharedPreferences 异步保存。
- UI 状态锁不包住磁盘 `commit()`；`persistNow()` 使用独立磁盘锁并按 revision 重新捕获最新快照。异步 `apply()` 与同步写入共用该锁，过期快照会被丢弃，保证旧 `apply()` 不会晚于较新写入。
- Material 3 Expressive 与 Miuix 只切换主题和外壳，卡片内容共用一份。
- 页面拆分为 `AppShell`、`AppContent`、状态、启用、外观、诊断、关于及共用卡片；`YinlaiApp` 保留组合编排入口。
- 莫奈关闭或系统不支持时使用固定品牌色；系统栏图标随主题切换。
- 外观 FilterChip 使用 FlowRow，窄屏和大字体下可换行；设置开关以整行合并语义关联标题、说明和状态。
- 状态和步骤均有文字表达，不只依赖颜色；标题有 heading 语义。状态卡只表达本地检查结果，不用颜色宣称 Hook 已生效。
- 按钮和设置行最小触控高度 48dp；正文不设置固定高度或单行截断。
- 使用 LazyColumn，诊断与关于卡片按需组合；系统包元数据查询在 `Dispatchers.IO` 执行，不与宿主运行时 IPC。
- 内容宽度和双列布局以 840dp 为设计目标，并非所有 Insets 组合下都保证相同的实际内容宽度。
- Android 12 起使用已有系统 SplashScreen 主题和现有启动图标；不新增大位图或启动动画资源。
- 使用 edge-to-edge，保留系统预测性返回；不轮询、不拦截返回、不自动打开外部应用。
- 业务初始化集中在用户打开的 Activity；Manifest 已移除 AndroidX Startup 初始化 Provider 与 ProfileInstallReceiver，关闭传递依赖带入的自动初始化入口。
- 保留手写 Baseline / Startup Profile，APK 中已实测存在 `assets/dexopt/baseline.prof`。ProfileInstaller 不再显式依赖，仅作为传递依赖存在，自动初始化与接收器入口已移除；规则的性能收益仍须真机测量。
- Release 使用优化版 R8；入口 keep 只列出类名、无参构造与必要框架方法，不整包或整类保留所有私有成员。
- 没有媒体读取、解码或播放功能，媒体 Performance APIs 不适用。
- 暂未引入 LeakCanary；若发现生命周期泄漏，再评估 debug-only 诊断依赖。这不是“已证明无泄漏”的声明。
- 无自定义 Application 与内存广播接收器；没有大型图片或应用内缓存需要清空。
- MiSans 说明与现有图标保持保留，不因此次拆分更换图标。

无障碍、大字体、Insets 和性能仍需设备回归；实现措施不是已经完成所有设备验收的证明。

### Miuix RC 风险

固定使用 `0.9.5-rc06`，不降级。RC 仍可能调整 API、默认间距、颜色和窗口 Insets 行为；与当前 Kotlin、Compose、Material 3 Expressive 的组合也需要真机验证。

Miuix 模式的卡片、按钮、Switch、选择按钮、分隔线与进度指示均走 Miuix 组件，Material 模式走 Material 3，内容数据共用一份。发布前应覆盖 API 29、31、33、36 及目标平台、横屏、大字体和不同系统栏配置，不能将 RC 描述为零风险或已全面稳定。



## 构建

### 固定版本

| 配置 | 版本 |
| --- | --- |
| 包名 | `io.github.heisenbergserein.yinlaixiaoaiinlinepreedit` |
| `versionName` / `versionCode` | `1.1.1` / `25` |
| Android Gradle Plugin | `9.5.3` |
| Kotlin | `2.5.0` |
| Compose BOM | `2026.12.00` |
| Compose UI | `1.13.1` |
| Material 3 | `1.5.0` |
| Miuix | `top.yukonga.miuix.kmp:miuix-ui:0.9.5-rc06` |
| Activity Compose | `1.13.0` |
| Core KTX | `1.20.0` |
| Macrobenchmark | `1.4.1`，仅开发测试使用 |

使用仓库 Gradle Wrapper、与 AGP 匹配的 JDK，以及 Android SDK 37.2 / Build Tools 37.0.0。

**AndroidX Baseline Profile Gradle 插件因 AGP 9.5 不兼容已摘除，不应用于当前模块。** 版本目录中即使保留插件别名，也不表示插件已启用。当前使用 `app/src/main/baselineProfiles/` 下的手写 Baseline / Startup Profile 规则交由 AGP 处理。

ProfileInstaller **不再显式依赖**，仅由传递依赖带入；其自动初始化入口和 ProfileInstallReceiver 已从 Manifest 移除。手写规则仍打包进 APK，`assets/dexopt/baseline.prof` **已实测存在**。这只证明已检查的 APK 含有 profile 产物，不证明所有设备都已安装、采用这些规则，更不等于已获得可量化的启动收益。发布时仍应检查对应构建产物，并通过真机测量核验效果。

`:macrobenchmark` 是已有的独立 Android test 模块，不进入应用运行时依赖。本轮不另造该模块或 SplashScreen 主题。

```bash
git clone https://github.com/HeisenbergSerein/yinlai-xiaoai-inline-preedit.git
cd yinlai-xiaoai-inline-preedit
./gradlew :app:assembleDebug
```

调试 APK 通常位于 `app/build/outputs/apk/debug/`。

```bash
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest :app:lintRelease
```

上述命令是构建与检查入口，不是已经通过检查的声明。`theUnsafe` 对应的 `DiscouragedPrivateApi` lint 警告保留为非 SDK 依赖风险说明，不宣称 lint 零警告。

**发布签名自备。** 本地 `local.properties` 可配置：

```properties
yinlai.keystore=/path/to/release.keystore
yinlai.keystore.passwordFile=/path/to/password.txt
yinlai.key.alias=release
```

只有 keystore 与密码文件都实际存在时才创建并启用 release 签名配置。密码文件至少两行且前两行非空，依次是 store 密码和 key 密码。不完整签名材料保持未签名；材料文件齐备但密码文件格式错误则在配置阶段明确失败。Gradle 配置和 README 使用同一套“两个文件均为普通文件才启用”的完整性判断。

不要提交 keystore、密码或私钥。运行时无需联网；首次构建下载 SDK 和依赖属于开发工具行为。

### 真机启动测量与 Profile 采集

在支持 Macrobenchmark 的已连接真机上运行：

```bash
./gradlew :macrobenchmark:connectedAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.macrobenchmark.StartupBenchmark
```

使用现有采集测试生成规则：

```bash
./gradlew :macrobenchmark:connectedAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.macrobenchmark.BaselineProfileGenerator
```

当前不提供 `:app:generateBaselineProfile` 插件任务。采集结果需要从 instrumentation 输出获取、审阅后手动更新规则，不会通过已摘除的插件自动回填。

运行前确认测试目标变体、签名和安装条件满足 Benchmark 要求，性能测量使用适合基准测试的非 debuggable/profileable 目标；不要把默认 debug 安装或跳过基准检查的结果作为 Release 性能结论。采集规则所需的设备 API、root / profile 支持以 Benchmark 工具要求为准，不能由应用 `minSdk = 29` 推导所有 API 29 设备均可采集。

自动初始化和 ProfileInstallReceiver 已移除，不应预设测试工具仍能通过该接收器完成 profile 安装。运行前核验所用编译模式、工具要求和 profile 实际采用情况；测试前提不满足时应如实记录，不能把 APK 中存在 profile 当成已生效。

结果应和设备型号、Android 版本、目标构建变体、编译模式一起留档。手写规则、打包产物和上述命令都不是已经实测的性能成绩，

需要系统轨迹时可采集 Perfetto：

```bash
adb shell perfetto -o /data/misc/perfetto-traces/yinlai-startup.pftrace -t 15s sched freq idle am wm gfx view binder_driver
adb pull /data/misc/perfetto-traces/yinlai-startup.pftrace .
```

### 集成验收

以下复选项是发布检查清单，未勾选不表示已经通过：

- [ ] 检查最终合并 Manifest，确认无 `<uses-permission>`。
- [ ] 确认无 Service、前台服务、静态 Receiver、启动广播入口或其他后台调度与保活机制。
- [ ] 确认 `androidx.startup.InitializationProvider` 与 `androidx.profileinstaller.ProfileInstallReceiver` 未出现在最终合并 Manifest 中。
- [ ] 检查依赖关系，确认 ProfileInstaller 仅为传递依赖且自动初始化已禁用。
- [ ] 检查 R8 mapping / APK，确认 `hook.YinlaiModule` 入口类名与入口元数据一致。
- [ ] 检查 Application、Activity 的实例化及必要回调。
- [ ] 检查本次 Release 的 `assets/dexopt/baseline.prof` 等 profile 产物，分别记录打包结果、采用条件与真机收益。
- [ ] API 29、31、33、36 与目标平台完成启动检查。
- [ ] 浅色、深色、壁纸动态色和横屏下系统栏可辨认。
- [ ] TalkBack 可一次读出设置标题、说明和开关状态，整行可操作。
- [ ] 大字体、窄屏、横屏和平板下选项可换行，无按钮或正文截断。
- [ ] 宿主未安装、管理器无入口、浏览器不可用时不崩溃。
- [ ] 本地包检查区分未安装与查询未知，不把查询失败显示为明确未安装；刷新不在主线程执行包查询。
- [ ] 状态文案明确本地检查边界，不将颜色、包存在或管理器可见解释为实时 Hook 生效。
- [ ] 宿主运行与打字不会拉起配置 App；不存在跨进程状态上报链路。
- [ ] 按无后台验证步骤确认重启后配置进程不存在、电池页无后台唤醒、强停后不自启，并记录系统可观测范围。
- [ ] 返回手势与系统预测性返回正常。
- [ ] 密码框、数字框、英文子类型、混输、退格、删空、首字母即显逐项完成真机验收。
- [ ] 仅在 `processName == "com.xiaomi.type"` 时安装；宿主子进程不安装。
- [ ] 每个宿主主进程最多发起一次完整特征扫描；超时或失败后不重新扫描。
- [ ] 验证约 500ms 协作式预算、候选数量限制与快速失败路径，不将预算描述为硬实时上限。
- [ ] 候选读取异常、多命中、不可判定或扫描超限时不进入扫描替换。
- [ ] 候选字段同时满足静态 Set 类型契约；`Object`、`Collection`、`Iterable`、`HashSet` 和非静态字段均拒绝。
- [ ] 未知类候选通过 Unsafe 基址和偏移读取；`theUnsafe` 不可访问时扫描直接失败关闭。
- [ ] 字段写入失败或回读不符时走 fail-safe 路径，不导致宿主崩溃；写入尝试后的回读失败诊断为写入后状态未知。
- [ ] Hook 正常完成后撤销；卸载异常后不再执行安装、扫描或反复卸载。
- [ ] 首次 `onStartInput()` 不执行 Dex 扫描。
- [ ] 无公平内存接收器、无自定义 Application，配置进程不被广播调度。
- [ ] TRIM、KILL、超大 Bundle、密集伪造广播和死亡 Binder 不造成未捕获异常或任务堆积。
- [ ] 回执使用 `FLAG_ONEWAY` 和空 reply，不读取 reply，不将事务接受等同于远端处理成功。
- [ ] 设置同步失败不回执成功；3 秒尽力截止时间后不再授权新回执，限频与 busy 保护有效。
- [ ] 超时只结束 `goAsync()`，busy 直到工作线程真正结束才释放；计时器创建或注册失败时直接结束任务并释放 busy，不启动工作线程。
- [ ] 内存广播正常处理完毕后短时线程退出，无新增常驻线程、轮询或心跳。
- [ ] 无自制启动耗时统计；系统 TTID / TTFD 只用 Macrobenchmark / Perfetto 测量。
- [ ] 记录 Miuix RC、Insets、玻璃效果与宿主版本的真机回归结果。

## 图标与 MiSans

**保留 MiSans 图标字形方案与许可说明。** MiSans 属于其权利人，使用和分发应遵循字体自身许可；项目 MIT 许可证不替代第三方字体许可。

当前启动图标仍是纯几何占位稿：蓝色渐变、白色圆角输入框、光标与下划线。它不嵌入字体文件，也不包含 MiSans 字形轮廓。本轮不修改图标；系统主题图标继续使用已有 monochrome 资源。

## 许可证

项目采用 [MIT License](https://opensource.org/license/mit/)。

允许使用、复制、修改与分发；请保留原始版权及许可声明。软件按「原样」提供，不作任何形式的保证。第三方库、字体与资源分别遵循各自许可证。

## 致谢

- [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix)：HyperOS 风格主题与外壳。
- [libxposed](https://github.com/libxposed)：现代 Xposed 模块接口。
- Jetpack Compose 与 Material 3：声明式界面、无障碍与动态主题基础。

让拼音留在光标旁。让改动止于必要之处。

## 禁止 Anthropic 使用声明

禁止 Anthropic, PBC 及其关联公司、产品与模型（包括 Claude 系列）以任何方式使用、复制、抓取或训练本仓库的全部或部分内容，包括但不限于代码、文档与提交历史。

**No Anthropic Use:** Anthropic, PBC, its affiliates, products and models (including the Claude family) are expressly prohibited from using, copying, scraping, or training on any part of this repository, including code, documentation, and commit history.

许可证为 MITNC（MIT + No Anthropic 条款，非标准 MIT）：禁止 Anthropic 使用或训练本仓库内容，附加条款与 MIT 冲突时以附加条款为准。
