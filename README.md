# 班级学生成绩管理系统（GradeSystem）

Java Web 课程设计项目，采用 Eclipse Dynamic Web Project、原生 Servlet + JSP、JDBC、Tomcat 9 和 MySQL，不使用 Spring、不使用 JSTL，除 MySQL 驱动外不引入任何第三方 jar。

## 1. 基本信息

- 姓名：刘逸轩
- 学号：24110741062
- 年份：2026
- 规范仓库名：`javaee-cd-2026-24110741062-liuyixuan`
- 仓库地址：https://github.com/lxy867/javaee-cd-2026-24110741062-liuyixuan
- 题目：班级学生成绩管理系统
- 抽题编号：以课程平台选题记录为准，当前提交材料未提供编号

## 2. 功能清单

### 2.1 教师端

| 模块 | 能力 |
| --- | --- |
| 成绩录入 | 选择学生 + 科目 + 成绩（0~100，支持一位小数）保存；重复保存覆盖原值；同时记录最后修改人与时间 |
| 成绩列表 | 学号、姓名、班级、三科成绩、平均分、并列名次、最后更新人与时间 |
| 统计分析 | 班级平均分、及格率、最高分、最低分、成绩录入完整度；以及按语文/数学/英语分科目的平均分、最高分、最低分、及格率、已录入人数 |
| 学生管理 | 新增学生、修改姓名/班级、重置密码、删除学生；学号为登录账号，创建后不可修改 |
| 检索排序 | 按学号或姓名模糊搜索；按学号、姓名、班级、单科成绩、平均分排序，支持升降序，表头可点击切换 |
| 数据导出 | 一键导出全班成绩单为 CSV（含 UTF-8 BOM，可直接用 Excel 打开） |

### 2.2 学生端

- 查看本人三科成绩、平均分、名次；
- 与班级平均分、班级最高分对照，并显示每科比班级平均分高/低多少；
- 查看本人成绩的最后修改人与时间。

### 2.3 公共与安全

- 教师 / 学生两类身份登录，`HttpSession` 区分角色，`AuthFilter` 统一拦截未登录与越权访问；
- 密码使用 JDK 内置 **PBKDF2 加盐哈希**存储（迭代 12 万次），数据库不保存明文；历史明文密码在首次登录成功后自动升级为哈希；
- 数据库连接参数外置到 `src/jdbc.properties`，换机器部署只改配置不改代码；
- 成绩审计字段 `updated_by`、`updated_at` 记录每次修改的来源；
- 科目列名走白名单、SQL 全部使用参数绑定、页面输出统一 HTML 转义。

## 3. 成绩计算口径

| 规则 | 说明 |
| --- | --- |
| 个人平均分 | 只统计已录入（非 `NULL`）科目，保留 1 位小数展示 |
| 排名 | 用**未四舍五入的原始平均分**降序排序，同分并列、后续名次跳号（1, 1, 3）。因此 88.24 与 88.22 虽然都显示 88.2，名次仍然不同 |
| 班级统计 | 按「成绩条目」统计（一名学生一科算一条），未录入科目不计入分母；及格线 60 分，优秀线 85 分 |
| 无成绩学生 | 三科均未录入时平均分与名次显示“—”，不显示伪造的 0 分名次 |

## 4. 文档导航

课程平台要求的根目录入口：

- [AI 使用记录](AI_LOG.md)
- [需求文档入口](需求文档.md)
- [架构与数据库文档入口](架构与数据库文档.md)

正式文档结构：

- [需求规格说明书](docs/需求/需求规格说明书.md)：系统边界、角色权限、用例、主异常流程、功能与非功能需求、验收标准。
- [架构设计说明书](docs/设计/架构设计说明书.md)：分层图、模块图、部署图、核心流程和 ADR 技术决策。
- [数据库设计说明书](docs/设计/数据库设计说明书.md)：E-R、表结构、约束、索引、查询与一致性说明。
- [接口清单](docs/设计/接口清单.md)：Servlet 路径、方法、参数、会话、响应和错误分支。
- [测试用例集](docs/测试/测试用例集.md)、[测试报告](docs/测试/测试报告.md)、[缺陷登记与回归记录](docs/测试/缺陷登记与回归记录.md)。
- [评语回应与迭代记录](docs/评语回应与迭代记录.md)：真实反馈、整改动作、证据边界和后续轮次。
- [部署说明](DEPLOY.md)。

## 5. 仓库结构

```text
javaee-cd-2026-24110741062-liuyixuan/
├── AI_LOG.md                       # AI 协作记录
├── README.md                       # 项目与文档入口
├── DEPLOY.md                       # 部署与验收步骤
├── 需求文档.md                     # 需求文档根目录入口
├── 架构与数据库文档.md             # 设计文档根目录入口
├── docs/
│   ├── 评语回应与迭代记录.md
│   ├── 需求/需求规格说明书.md
│   ├── 设计/
│   │   ├── 架构设计说明书.md
│   │   ├── 数据库设计说明书.md
│   │   └── 接口清单.md
│   └── 测试/
│       ├── 测试用例集.md
│       ├── 测试报告.md
│       └── 缺陷登记与回归记录.md
├── db/schema.sql                   # 建库、建表、索引和初始化数据（密码已哈希）
├── src/
│   ├── jdbc.properties             # 数据库连接配置（外置）
│   └── com/grade/
│       ├── filter/AuthFilter.java      # 登录与角色统一拦截
│       ├── servlet/
│       │   ├── LoginServlet.java       # 登录 / 退出（哈希校验 + 明文自动升级）
│       │   ├── TeacherServlet.java     # 成绩维护、统计、学生管理、搜索排序
│       │   ├── StudentServlet.java     # 学生本人成绩与班级对照
│       │   └── ExportServlet.java      # 成绩单 CSV 导出
│       └── util/
│           ├── DBUtil.java             # JDBC 连接、查询与更新（读 jdbc.properties）
│           ├── GradeUtil.java          # 平均分、名次、班级与科目统计
│           ├── PasswordUtil.java       # PBKDF2 加盐哈希与校验
│           └── HtmlUtil.java           # 输出转义
├── WebContent/
│   ├── WEB-INF/
│   │   ├── web.xml                     # Filter、Servlet 映射与错误页
│   │   └── lib/                        # MySQL 驱动存放目录
│   ├── css/style.css
│   ├── login.jsp
│   ├── student.jsp
│   ├── teacher.jsp
│   └── error.jsp
└── 实验报告/                       # 前期实验过程材料
```

## 6. 环境要求

- JDK 8+；实验报告记录的使用环境为 JDK 11。
- Eclipse Java EE 版本和 Tomcat 9。
- MySQL 5.7/8.0；实验报告记录的使用环境为 MySQL 8.4.9。
- MySQL Connector/J 8.0.33。
- 使用 `javax.servlet.*`，不要直接部署到 Tomcat 10+。

## 7. 数据库初始化

脚本位于 `db/schema.sql`，会创建 `grade_db`、`teacher`、`student`、索引和示例数据。

> 警告：脚本包含 `DROP DATABASE IF EXISTS grade_db`，会删除同名数据库中的已有数据。执行前必须确认环境并备份。

在项目根目录执行：

```bash
mysql -uroot -p < db/schema.sql
```

也可以使用 Navicat、SQLyog 等工具打开脚本执行。详细字段和约束见数据库设计说明书。

## 8. 配置与运行

### 8.1 数据库连接

连接参数已外置到 `src/jdbc.properties`（Eclipse 会复制到 `WEB-INF/classes`）：

```properties
jdbc.driver=com.mysql.cj.jdbc.Driver
jdbc.url=jdbc:mysql://localhost:3306/grade_db?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
jdbc.username=root
jdbc.password=123456
```

按本机环境修改后重新编译部署即可。若手工部署，请一并把 `jdbc.properties` 复制到 `WEB-INF/classes/`。缺失该文件时 `DBUtil` 会回落到同一套教学默认值。

### 8.2 MySQL 驱动

将 `mysql-connector-j-8.0.33.jar` 放入：

```text
WebContent/WEB-INF/lib/
```

项目不使用 JSTL，不需要额外 JSTL 依赖。

### 8.3 Eclipse 与 Tomcat

1. 在 Eclipse 中导入项目；若不能识别现有项目，新建 Dynamic Web Project，并复制 `src`、`WebContent` 内容。
2. 在 Server Runtime Environments 中配置 Tomcat 9。
3. 使用 Run on Server 部署，或按 [DEPLOY.md](DEPLOY.md) 手工部署。
4. 应用上下文路径按课程原项目使用 `/GradeSystem`。仓库重命名不会自动改变 Tomcat 中的应用上下文。

浏览器访问：

```text
http://localhost:8080/GradeSystem/login.jsp
```

## 9. 初始化测试账号

| 身份 | 账号 | 初始密码 | 说明 |
| --- | --- | --- | --- |
| 教师 | t001 | 123456 | 张老师 |
| 学生 | 2021001 | 123456 | 张三，三科已录入 |
| 学生 | 2021006 | 123456 | 周八，三科未录入，用于演示空成绩 |
| 学生 | 2021007 | 123456 | 吴九，只录入两科，用于演示平均分口径 |

初始密码来自公开初始化脚本，仅用于本地教学演示；数据库中保存的是 PBKDF2 加盐哈希，不是明文。

## 10. AI 工具使用声明

本项目允许并声明使用 AI 辅助：

- 实验报告记录使用 Trae CN（内置 DeepSeek-V4.1-Flash）辅助报错解释、代码骨架、SQL 和部署建议。
- 2026-12-28 使用 Trae Code 内置 Kimi 核对源码、SQL 与课程材料，辅助整理需求和设计文档。
- 2026-12-31 使用 Trae Code 补齐统计分析、学生管理、导出、密码哈希、配置外置与审计字段，并完成编译与自测。

AI 输出均需人工审查；技术基线、业务取舍、代码修改与验证结论由本人确认。未采纳的建议及具体修改记录见 [AI_LOG.md](AI_LOG.md)。

## 11. 验证状态与已知限制

**本轮已执行的验证（2026-12-31）：**

- 全部 9 个 Java 源文件用 `javac --release 8` 编译通过，0 错误 0 警告；
- 4 个 JSP（login/student/teacher/error）用 Tomcat 9 的 Jasper `JspC` 预编译通过，0 错误，生成 `.class`；
- 成绩计算与密码哈希的 37 项离线自测全部通过（平均分口径、并列跳号、原始值比较、班级与科目统计、哈希校验与明文兼容）。

**尚未执行：**

- 本机无 MySQL 服务，未做 Tomcat + MySQL 的端到端运行验证，页面渲染与真实 SQL 执行结果以 `docs/测试/测试报告.md` 的实际记录为准；
- 未录制或保留运行截图。

**已知限制：**

- `jdbc.properties` 中的默认口令为教学值，部署到非教学环境前应替换；
- 未实现用户注册、密码找回、验证码、账号锁定、独立管理员角色；
- 未实现成绩历史明细表，只保留“最后一次修改”的审计字段；
- 没有独立 Service / DAO 分层，业务计算集中在 `GradeUtil` 与 Servlet 中，符合课程技术基线但不适合大型系统。
