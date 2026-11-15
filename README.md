# Java AI Agent

一个使用 Java 编写的命令行 AI 助手学习项目，练习大模型接口调用、工具封装与工具执行。

## 功能

- 命令行多轮聊天
- 查询本机日期和时间
- 通过高德 API 查询城市天气
- 使用 Tool 接口统一封装工具
- 根据 AI 返回的工具名称和参数，执行对应工具

## 工作流程

以查询天气为例：

```text
用户输入：上海现在多少度？
        ↓
AI 选择工具：天气#上海
        ↓
Java 查找并执行 WeatherTool
        ↓
查询行政区编码，再查询天气
        ↓
输出天气、温度、湿度和数据发布时间
```

当前使用提示词约定“工具名#参数”的文本格式，由 Java 解析并执行。

## 代码结构

```text
Magent260101/
├── Magent.java        # 程序入口、聊天与工具调度
├── Tool.java          # 工具接口
├── ToolRegister.java  # 工具注册
├── TimeTool.java      # 日期和时间工具
├── WeatherTool.java   # 天气查询工具
├── .gitignore
└── README.md
```

## 运行环境

- JDK 17
- Jackson：用于 JSON 序列化与解析
- DeepSeek API Key
- 高德开放平台 Web 服务类型的 Key

当前仓库保存的是 Java 源码，尚未配置 Maven 或 Gradle。
运行前需要在 IDEA 项目中添加 Jackson 的 databind、core、annotations 依赖。

## 配置与运行

代码的包名为 `Magent260101`，请在 Java 源码目录中保留对应的包结构。

在 IDEA 中打开 Magent 的运行配置，添加环境变量：

| 变量名 | 用途 |
| --- | --- |
| DEEPSEEK_API_KEY | 大模型接口访问凭证 |
| AMAP_WEATHER_KEY | 高德接口访问凭证 |

运行 `Magent.main()`，在控制台输入问题。
输入 `exit` 退出程序。

真实 Key 仅保存在本地配置中，不写入源代码。

## 当前限制

- 工具选择依赖模型遵守文本格式，尚未采用原生工具调用协议
- 聊天历史使用 StringBuilder 保存，尚未控制长度
- 网络异常处理和自动化测试仍需完善
- 天气数据可能存在更新延迟，请关注返回的地区和发布时间

## 后续计划

- 将代码检查和修改能力迁移为独立工具
- 完善异常处理，避免单次工具失败导致程序退出
- 增加请求超时和接口结果校验
- 引入构建工具，简化依赖配置
  