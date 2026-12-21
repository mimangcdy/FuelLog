# 加油记账（FuelLog）

一款**纯本地、单机、零联网**的安卓原生加油记账 App。用于记录汽车加油数据，自动计算油耗与油费。所有数据仅保存在手机本地（Room 数据库），**不联网、无后端、不上传任何数据到服务器**。

## 功能特性

- **记录加油数据**：加油时间（默认当前时间，可手动修改）、总里程、加油升数、加油总金额、备注
- **自动计算**（严格执行）：
  - 本次加油行驶里程 = 当前总里程 − 上一条记录总里程
  - 油价 = 加油金额 ÷ 加油升数
  - 本轮每公里油费 = 加油金额 ÷ 本次行驶里程
  - 百公里油耗 =（加油升数 ÷ 本次行驶里程）× 100
  - 第一条记录不计算派生字段，显示「无」
  - 总里程倒挂时弹窗提示，由用户选择是否继续保存
  - 数值统一保留 2 位小数（可在设置中调整）
- **记录列表**：按时间倒序，滑动查看，长按进入批量删除
- **数据筛选**：按年份、月份筛选
- **统计汇总**：全部历史汇总、按年度统计、月度统计，以及油耗趋势折线图、油价趋势图、月度花费柱状图
- **导入导出**：CSV 导出/导入（字段顺序与表格一致，导入时校验格式）
- **设置**：深色/浅色主题、小数位数设置、重置全部数据（二次确认）
- **备注**：每条记录支持记录加油站、油品、路况等信息

## 技术栈

- 语言：Kotlin
- UI：Jetpack Compose + Material 3
- 数据库：Room（本地 SQLite）
- 架构：MVVM（ViewModel + Repository + Flow）
- 图表：Compose Canvas 自绘（无第三方图表库）
- 最低版本：Android 10（API 29），目标 Android 14（API 34）

## 如何在 Android Studio 运行

### 环境要求

- Android Studio（推荐 Hedgehog 2023.1.1 或更新版本，内含 JDK 17）
- Android SDK 34
- 联网（首次构建需下载依赖）

### 运行步骤

1. **打开项目**
   - 启动 Android Studio，选择 `Open`，选中本项目根目录 `FuelLog` 文件夹。
   - 等待 Gradle Sync 完成（首次会自动下载依赖，可能需要几分钟）。

2. **配置 SDK**（如未自动识别）
   - 若提示 `local.properties` 缺失，Android Studio 会自动生成，或手动在项目根目录创建 `local.properties`：
     ```
     sdk.dir=C\:\\Users\\你的用户名\\AppData\\Local\\Android\\Sdk
     ```
     （macOS 为 `sdk.dir=/Users/你的用户名/Library/Android/sdk`）

3. **运行**
   - 点击工具栏绿色运行按钮（▶），或 `Run > Run 'app'`。
   - 选择已连接的安卓真机（需开启 USB 调试）或创建一个模拟器（API 29+）。
   - 等待构建完成，App 会自动安装并启动。

### 命令行构建（可选）

在项目根目录执行：

```bash
# Windows
gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`，可直接安装到手机。

## CSV 导入导出说明

### 导出

1. 打开 App，进入底部「设置」页。
2. 点击「导出 CSV」。
3. 系统文件选择器会要求你选择保存位置和文件名，确认后即在手机本地生成 CSV 文件。

### 导出文件格式

文件为 UTF-8（带 BOM，Excel/WPS 可直接打开不乱码），第一行为表头，字段顺序如下：

```
序号,加油时间,总里程,加油升数,加油价格,本轮每公里所需油费,百公里油耗,油价,本次加油行驶里程,备注
1,2026-12-01 08:30,15000.00,40.00,320.00,0.50,8.00,8.00,800.00,中石化 92#
2,2026-12-15 18:20,15850.00,38.50,310.00,0.36,4.53,8.05,850.00,高速路况
```

- **加油时间**格式固定为 `yyyy-MM-dd HH:mm`（24 小时制）。
- 派生字段（每公里油费、百公里油耗、油价、行驶里程）在导出时为已计算值；导入时这些列会被忽略并**重新计算**，保证数据一致。
- 备注包含逗号、引号、换行时会自动用双引号包裹转义。

### 导入

1. 进入「设置」页，点击「导入 CSV」。
2. 选择要导入的 CSV 文件。
3. App 会解析并校验：
   - **列数校验**：至少需要 `序号、加油时间、总里程、加油升数、加油价格` 5 列（表头可有可无）。
   - **时间格式校验**：必须为 `yyyy-MM-dd HH:mm`。
   - **数值校验**：加油升数必须大于 0，数值必须为合法数字。
   - 异常行会被跳过，并在结果提示中告知有多少行异常。
4. 导入成功后，所有记录的派生字段会按导入顺序**自动重新计算**。

### 准备导入文件的建议

- 直接用 App「导出 CSV」得到的文件作为模板，编辑后导入最稳妥。
- 若用 Excel 编辑，注意保存为 CSV 时时间列需保持 `yyyy-MM-dd HH:mm` 文本格式（避免 Excel 自动改格式）。
- 建议导入前先备份原数据（先导出一份）。

## 数据与隐私

- 所有数据仅存储在手机本地 `fuel_log.db`（Room/SQLite）中。
- App **未申请任何网络权限**，也不会将数据上传到任何服务器。
- 卸载 App 会删除本地数据，重要数据请定期用「导出 CSV」备份。

## 项目结构

```
app/src/main/java/com/example/fuellog/
├── data/          # Room 实体、DAO、数据库、Repository
│   ├── FuelRecord.kt
│   ├── FuelRecordDao.kt
│   ├── AppDatabase.kt
│   └── FuelRepository.kt
├── ui/            # Compose 页面
│   ├── MainActivity.kt
│   ├── MainViewModel.kt
│   ├── RecordListScreen.kt
│   ├── RecordEditDialog.kt
│   ├── FilterDialog.kt
│   ├── StatsScreen.kt
│   ├── SettingsScreen.kt
│   ├── Charts.kt
│   ├── Theme.kt
│   └── FormatUtil.kt
└── util/          # 工具
    ├── FuelCalculator.kt   # 油耗计算引擎
    ├── StatsCalculator.kt  # 统计汇总
    ├── CsvUtil.kt          # CSV 导入导出
    └── SettingsStore.kt    # 设置存储
```

## License

MIT
