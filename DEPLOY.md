# 部署说明

本文提供班级学生成绩管理系统的可复现部署步骤和验收方法。步骤是部署操作说明，不代表本轮已在本机重新执行；实际验证结果见 `docs/测试/测试报告.md`，未执行的部分在报告中明确标注。

## 1. 环境

| 软件 | 兼容要求 | 实验报告记录环境 |
| --- | --- | --- |
| JDK | 8 或 11 | JDK 11.0.32.1 |
| Tomcat | 9.x | Tomcat 9.0.123 |
| MySQL | 5.7/8.0 | MySQL 8.4.9 |
| MySQL 驱动 | Connector/J | 8.0.33 |
| IDE | Eclipse Java EE | Eclipse Dynamic Web Project |

项目使用 `javax.servlet.*`，不能直接部署到 Tomcat 10+。不需要 Spring、Maven、JSTL 或 Docker。

## 2. 初始化数据库

1. 启动 MySQL，并确认可以使用管理员账号登录。
2. 检查是否已有需要保留的 `grade_db` 数据。
3. 执行 `db/schema.sql`：

```bash
mysql -uroot -p < db/schema.sql
```

脚本包含 `DROP DATABASE IF EXISTS grade_db`，会清空同名数据库。它只应用于课程初始化或可重置环境，不能在含重要数据的环境直接执行。

成功执行后应存在：

- 数据库 `grade_db`；
- `teacher`、`student` 两张表，含 `updated_by`、`updated_at` 审计列与姓名、班级索引；
- 1 名示例教师（`t001` / `123456`）和 7 名示例学生（初始密码均为 `123456`）；
- 表中 `password` 列保存的是 PBKDF2 加盐哈希（形如 `PBKDF2WithHmacSHA256$120000$...$...`），不是明文。

> 若使用过旧版脚本升级，可只执行增量语句：
>
> ```sql
> ALTER TABLE teacher MODIFY password VARCHAR(200) NOT NULL;
> ALTER TABLE student MODIFY password VARCHAR(200) NOT NULL;
> ALTER TABLE student
>   ADD COLUMN updated_by VARCHAR(50) DEFAULT NULL COMMENT '最后修改成绩的教师工号',
>   ADD COLUMN updated_at DATETIME DEFAULT NULL COMMENT '最后修改成绩的时间',
>   ADD INDEX idx_student_name (name),
>   ADD INDEX idx_student_class (class_name);
> ```
>
> 已有明文密码不需要手工转换：用旧密码登录成功后，`LoginServlet` 会自动把该行改写为哈希值。

## 3. 配置应用

1. 打开 `src/jdbc.properties`，按本机环境核对 `jdbc.url`、`jdbc.username`、`jdbc.password`。
2. 将 `mysql-connector-j-8.0.33.jar` 复制到 `WebContent/WEB-INF/lib/`。
3. 不要将 `servlet-api.jar`、`jsp-api.jar` 放入 `WEB-INF/lib`，避免与 Tomcat 自带类冲突。
4. 确认 `jdbc.properties` 会被复制到 `WEB-INF/classes/`：Eclipse 默认会把 `src` 下的非 Java 资源一起输出；手工部署时需自行复制。

配置文件缺失时 `DBUtil` 会回落到 `localhost:3306/grade_db`、`root/123456` 的教学默认值，仍可运行，但部署前建议显式配置。

## 4. Eclipse 部署

1. 导入 Existing Projects into Workspace；若项目元数据缺失，新建 Dynamic Web Project 并复制 `src` 与 `WebContent`。
2. 配置 JDK 和 Tomcat 9 Server Runtime。
3. 确认 Java 编译输出到 `WebContent/WEB-INF/classes`。
4. 右键项目，选择 Run As → Run on Server。
5. 上下文路径设置为 `/GradeSystem`。

## 5. 手工部署到独立 Tomcat

1. 编译 `src` 下所有 Java 类，将 `.class` 按包结构放入 `WebContent/WEB-INF/classes`，并把 `jdbc.properties` 一并复制进去。
2. 确保 JSP、CSS、`WEB-INF/web.xml`、编译类和 MySQL 驱动完整。
3. 将应用目录复制到 Tomcat 9 的 `webapps/GradeSystem`，或按等价结构制作 WAR 后部署。
4. 启动 Tomcat 9，检查日志中没有类加载、JSP 编译或驱动异常。
5. 若原同名目录与 WAR 同时存在，应先明确部署来源，避免 Tomcat 使用旧展开目录。

应用目录至少应包含：

```text
GradeSystem/
├── login.jsp
├── student.jsp
├── teacher.jsp
├── error.jsp
├── css/style.css
└── WEB-INF/
    ├── web.xml
    ├── classes/
    │   ├── jdbc.properties
    │   └── com/grade/...
    └── lib/mysql-connector-j-8.0.33.jar
```

## 6. 部署后验收

访问：

```text
http://localhost:8080/GradeSystem/login.jsp
```

按以下顺序检查并记录实际结果：

1. 页面标题和登录表单正常显示，中文无乱码。
2. 教师使用 `t001 / 123456` 登录，能看到统计卡片、按科目统计表和成绩列表。
3. 选择一名学生和一个科目，输入合法的 0～100 分并保存，页面出现“录入成功”，该行“最后更新”出现教师工号与时间。
4. 检查列表中的成绩、个人平均分和名次与计算规则一致（平均分 1 位小数、同分并列跳号）。
5. 按学号或姓名搜索、点击表头切换排序，结果符合预期。
6. 新增一名学生（学号不重复）、修改其姓名与班级、重置密码、再删除，四种操作均给出对应提示。
7. 点击“导出成绩单 CSV”，下载文件用 Excel 打开中文不乱码，名次与页面一致。
8. 退出后使用学生 `2021001 / 123456` 登录，只能看到本人成绩，并能看到与班级平均分的对比。
9. 未登录或角色不符访问 `/teacher`、`/student`、`/export`，应返回登录页。
10. 输入超范围分数和非法科目，应出现错误提示且数据库不更新。
11. 使用独立数据库查询核对成绩确实写入 `student` 表，且 `password` 列是哈希串而非明文。

详细用例及记录表见 `docs/测试/测试用例集.md` 和 `docs/测试/测试报告.md`。

## 7. 故障排查

| 现象 | 优先检查 |
| --- | --- |
| `ClassNotFoundException` | MySQL 驱动是否位于 `WEB-INF/lib`，驱动类是否与版本匹配 |
| `CommunicationsException` / 连接被拒绝 | MySQL 服务是否启动、3306 端口是否监听、主机与端口是否正确 |
| 时区或 Public Key Retrieval 错误 | JDBC URL 的 `serverTimezone`、`allowPublicKeyRetrieval` 参数 |
| 读取 `jdbc.properties` 不生效 | 文件是否在 `WEB-INF/classes` 根目录，键名是否为 `jdbc.url` / `jdbc.username` / `jdbc.password` |
| 登录提示账号密码错误但库里写着 123456 | 确认该行是否为哈希串；旧明文需要成功登录一次才会自动升级 |
| 中文乱码 | JSP/请求 UTF-8、数据库 `utf8mb4`、连接字符集 |
| CSV 用 Excel 打开乱码 | 必须保留响应首部的 UTF-8 BOM，不要用文本编辑器另存为 ANSI |
| Servlet 类找不到或 API 冲突 | 是否使用 Tomcat 9；是否误引入 `jakarta.*` 或重复打包 Servlet API |
| 页面显示旧内容 | 浏览器缓存、Tomcat 旧展开目录、编译输出是否更新 |

## 8. 独立复现状态

当前未记录搭档或教师按本文件完成独立部署的证据。后续独立验证应记录验证人、环境版本、执行日期、结果和问题，不应预写“复现成功”。
