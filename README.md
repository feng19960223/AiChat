# AiStreamOutDemo

Android 聊天演示。用户发出问题后，回答按模拟流式分段追加，并用 [Markwon](https://github.com/noties/Markwon) 4.6.2 渲染 Markdown。

应用包名 `com.archean.demo.stream`，入口是 `ChatActivity`。没有接入真实大模型，回复是本地固定示例，只会把用户问题写进开头。

## 支持

### 对话

- 本地模拟流式输出，按小段刷新同一条回答
- 流式过程中公式、表格、代码块会跟着内容更新

### Markdown

- 标题 `#` 到 `######`，段落、换行
- 粗体 `**`、斜体 `*`、删除线 `~~`
- 链接 `[文字](地址)`，以及文本里的自动链接
- 图片 `![说明](地址)`，用 Glide 加载
- 行内代码 `` `code` ``
- 围栏代码块 ` ``` `、`~~~`，以及 4 空格缩进代码块
- 引用 `>`、分割线 `---`
- 无序列表、有序列表、嵌套列表
- 任务列表 `- [ ]`、`- [x]`
- GFM 表格，含左对齐、居中、右对齐，表格区域可横向滑动

### 代码高亮

围栏代码块带语言名时着色，并提供复制。当前语法包：

- Java
- Kotlin
- JavaScript
- JSON
- Python

没有语言名的代码块仍显示深色代码区，只是不做着色。

### 公式

引擎是 jlatexmath。

- 行内公式：同一行里的 `$$E=mc^{2}$$`
- 块级公式：单独成行的 `$$` 开始和结束
- 整行只有 `$$公式$$` 时，会按块级公式显示，过宽可以横向滑动
- 长按公式可以复制、分享
- 流式输出里还没写完的块级公式先显示灰色原文，闭合后再绘制
- 公式渲染失败时显示红色原文

### HTML

这些标签有对应样式：

| 标签 | 效果 |
| --- | --- |
| `h1`–`h6` | 标题 |
| `b` `strong` | 粗体 |
| `i` `em` `cite` `dfn` | 斜体 |
| `s` `del` | 删除线 |
| `u` `ins` | 下划线 |
| `a` | 链接 |
| `img` | 图片，支持 `width` |
| `ul` `ol` `li` | 列表 |
| `blockquote` | 引用 |
| `sub` `sup` | 下标、上标 |
| `br` | 换行 |
| `span` `font` | 文字颜色，读 `color` 或 `style="color:..."` |

`p`、`div` 里的文字会保留，并按块换行，没有单独的段落样式。

## 不支持

### 对话

- 真实大模型接口、多轮上下文、联网搜索
- 按用户问题生成不同的 Markdown，示例内容是固定的

### Markdown

- 脚注、定义列表、`==高亮==`
- Markdown 上标、下标语法
- Emoji 短代码，例如 `:smile:`。直接写入的表情字符可以显示
- 目录、脚注式参考之外的扩展语法

### 公式

- 单个 `$...$`
- `\(...\)`、`\[...\]`
- KaTeX。命令覆盖比 KaTeX 少，`align*` 这类环境要写成 `aligned`
- 行内公式单独横向滑动。比屏幕宽时会被缩小塞进当前行
- 围栏代码里的 `$$` 不会当成公式

### HTML

- `<table>`、`<thead>`、`<tbody>`、`<tr>`、`<td>`、`<th>` 不会排成表格。表格请用 Markdown
- `<strike>` 没有删除线，删除线用 `<s>` 或 `<del>`
- `<hr>` 不会画分割线
- `<code>`、`<pre>` 不会变成代码块，代码块请用 Markdown 围栏
- 其他没有列出的标签只保留其中的文字，或直接忽略

### 代码高亮

- Java、Kotlin、JavaScript、JSON、Python 以外的语言不做着色
- 不支持 Mermaid 等图表代码块

### 图片

- 比屏幕宽的图片会缩小到屏幕宽度，不能单独横向滑动
- 加载图片需要网络

## 环境

- JDK 17
- Android Gradle Plugin 8.1.2
- Gradle 8.7
- `compileSdk` / `targetSdk` 34
- `minSdk` 23

## 构建

用 Android Studio 打开工程后直接运行 `app`，或在项目根目录执行：

```bat
gradlew.bat :app:assembleDebug
```

命令行编译时请把 `JAVA_HOME` 指到 JDK 17。依赖已下载过时可以加上 `--offline`。

## 目录

- `app`：聊天界面、Markdown 样式和示例数据
- `markwon`：Markwon 4.6.2 源码。流式刷新、代码块、公式绘制等处有本地修改

Markwon 原项目使用 Apache License 2.0。

## 界面

![聊天界面](img/screen.jpg)
