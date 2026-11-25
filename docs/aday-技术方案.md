# aday 技术方案与实施步骤

## 1. 技术选型

- **开发语言**：Kotlin
- **UI 框架**：Jetpack Compose + Material 3（自定义类 Obsidian 极简浅色 / 深色主题，1dp 细线边框、低饱和中性配色）
- **架构模式**：单 Activity + MVVM（`ViewModel` + `StateFlow` 单向数据流）
- **本地存储**：
  - **Room (SQLite)**：持久化每日各时段的文字记录与媒体索引。
  - **App 私有目录 (`filesDir/media/`)**：统一拷贝保存拍照、录像、录音以及从相册/文件选择器导入的媒体文件，避免外部删除导致记录失效。
- **多媒体与系统能力**：
  - **图片与视频首帧缩略图**：`Coil`（`coil-compose` + `coil-video`）
  - **拍照 / 录像 / 相册选择**：`ActivityResultContracts` + `FileProvider`（按需申请相机权限，兼容各品牌机型）
  - **视频播放**：`AndroidX Media3 (ExoPlayer)`
  - **录音与音频播放**：`MediaRecorder`（`.m4a` AAC 编码）实现内置极简录音机；`MediaPlayer` 实现音频播放、暂停与进度拖动
- **三栏抽屉交互**：自研双向侧边栏容器，同时支持**左右滑动手势**与**顶部按钮点击**展开左/右侧边栏。

---

## 2. 数据结构与排序规则

### 2.1 数据库表设计
- **`TextSlotEntity`**：`date` (`YYYY-MM-DD`) + `slotIndex` (`0..47`) 联合主键、`content`、`updatedAt`
- **`MediaItemEntity`**：`id`、`date`、`slotIndex` (`0..47`)、`type` (`IMAGE | VIDEO | AUDIO`)、`filePath`、`durationMs`、`createdAt`

### 2.2 时段索引与「新的一栏永远在上」排序规则
- **`slotIndex` 定义**：按自然时间从 `0` 到 `47` 编号（`0` = `00:00 - 00:30`，`47` = `23:30 - 24:00`）。
- **主窗口列表构建**：
  - 生成展示列表时采用**倒序**（`47 downTo 0`），使 `23:30 - 24:00` 始终位于最上方、`00:00 - 00:30` 位于最底部，保证**新的一栏永远在上**。
  - 打开「今天」时，计算当前时间对应的 `currentSlotIndex`，自动将 `LazyColumn` 定位到该倒序下标 `47 - currentSlotIndex`。
- **左侧日期目录**：查询所有存在记录的 `DISTINCT date` 并并入今天，按日期从旧到新（升序）排列，与参考图保持一致（今天在最底部）。
- **右侧当日总览**：查询当日所有文字与媒体记录，按 `type` 分组，组内按 `slotIndex DESC, createdAt DESC`（新记录在上）排列；点击记录可直接预览/播放，或通过 `47 - slotIndex` 精确定位回主窗口对应时段栏。

---

## 3. 包结构规划 (`com.aday.app`)

```text
app/src/main/java/com/aday/app/
├── data/
│   ├── local/          # Room Database, Entity, Dao, MediaStorageManager
│   └── repository/     # JournalRepository
├── media/              # AudioRecorderManager, AudioPlayerManager
├── ui/
│   ├── theme/          # Obsidian 极简浅/深色配色与排版常量
│   ├── state/          # AdayViewModel, AdayUiState
│   └── components/     # 双向抽屉、48栏倒序时间轴、4方框、文字编辑弹窗、媒体详情与播放弹窗
└── MainActivity.kt
```

---

## 4. 实施步骤

1. **步骤 1：初始化工程骨架与权限配置**
   - 创建 Gradle (KTS) Android 工程、依赖版本目录（`libs.versions.toml`）、`AndroidManifest.xml` 与 `FileProvider`。
2. **步骤 2：搭建本地存储与媒体管理层**
   - 实现 Room 数据库、DAO 查询与本地文件拷贝/清理工具 `MediaStorageManager`。
3. **步骤 3：构建极简主题与三栏主框架**
   - 完成浅色/深色主题、顶部导航栏、双向抽屉容器、左侧日期目录及右侧 4 板块当日总览。
4. **步骤 4：实现 48 栏倒序时间轴与 4 方框交互**
   - 实现 `47 downTo 0`（新的一栏永远在上）时间轴与打开「今天」自动定位；完成点击进入「文字 / 图片 / 视频 / 录音」方框后的完整查看、编辑、拍照、录像、录音、从相册/文件上传及音视频播放。
5. **步骤 5：联动打通与构建检查**
   - 打通右侧总览定位跳转（`47 - slotIndex`）、左侧历史日期切换与补记，并检查工程编译或给出打包 `.apk` 说明。
