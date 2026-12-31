<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.net.URLEncoder" %>
<%@ page import="java.util.List, java.util.Map" %>
<%@ page import="com.grade.util.GradeUtil, com.grade.util.HtmlUtil" %>
<%
    String ctx = request.getContextPath();
    List<Map<String, Object>> students = (List<Map<String, Object>>) request.getAttribute("students");
    List<Map<String, Object>> allStudents = (List<Map<String, Object>>) request.getAttribute("allStudents");
    Map<String, Object> stat = (Map<String, Object>) request.getAttribute("stat");
    List<Map<String, Object>> subjectStat = (List<Map<String, Object>>) request.getAttribute("subjectStat");
    Map<String, Object> editStudent = (Map<String, Object>) request.getAttribute("editStudent");
    Map<String, String> sortLinks = (Map<String, String>) request.getAttribute("sortLinks");
    Map<String, String> sortMarks = (Map<String, String>) request.getAttribute("sortMarks");
    String msg = (String) request.getAttribute("msg");
    String msgLevel = (String) request.getAttribute("msgLevel");
    String q = (String) request.getAttribute("q");
    String qEnc = (String) request.getAttribute("qEnc");
    String sort = (String) request.getAttribute("sort");
    String order = (String) request.getAttribute("order");
    if (students == null || stat == null) {
        response.sendRedirect(ctx + "/login.jsp?denied=1");
        return;
    }
    String keep = "&q=" + qEnc + "&sort=" + sort + "&order=" + order;

    boolean editing = editStudent != null;
    String fSno = editing ? String.valueOf(editStudent.get("sno")) : "";
    String fName = editing ? String.valueOf(editStudent.get("name")) : "";
    String fClass = editing && editStudent.get("class_name") != null
            ? String.valueOf(editStudent.get("class_name")) : "";
%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>教师 - 成绩管理</title>
    <link rel="stylesheet" href="<%=ctx%>/css/style.css">
</head>
<body>
<div class="container wide">
    <div class="topbar">
        <span class="title">班级学生成绩管理系统</span>
        <span class="user">教师：<%=HtmlUtil.esc(session.getAttribute("realname"))%></span>
        <span class="actions">
            <a class="btn" href="<%=ctx%>/export">导出成绩单 CSV</a>
            <a class="btn btn-plain" href="<%=ctx%>/login?action=logout">退出登录</a>
        </span>
    </div>

    <% if (msg != null) { %>
    <div class="msg <%= "err".equals(msgLevel) ? "err" : "" %>"><%=HtmlUtil.esc(msg)%></div>
    <% } %>

    <!-- ============ 班级统计 ============ -->
    <div class="stats">
        <div class="stat">
            <div class="label">班级平均分</div>
            <div class="value"><%=GradeUtil.fmtScore(stat.get("avg"))%></div>
        </div>
        <div class="stat">
            <div class="label">及格率</div>
            <div class="value"><%=GradeUtil.fmtPercent(stat.get("passRate"))%></div>
        </div>
        <div class="stat">
            <div class="label">最高分</div>
            <div class="value"><%=GradeUtil.fmtScore(stat.get("max"))%></div>
        </div>
        <div class="stat">
            <div class="label">最低分</div>
            <div class="value"><%=GradeUtil.fmtScore(stat.get("min"))%></div>
        </div>
        <div class="stat">
            <div class="label">成绩录入完整度</div>
            <div class="value"><%=GradeUtil.fmtPercent(stat.get("fillRate"))%></div>
        </div>
    </div>

    <div class="panel">
        <h2>按科目统计</h2>
        <p class="hint">
            共 <%=stat.get("studentCount")%> 名学生，其中 <%=stat.get("scoredStudents")%> 名已录入成绩，
            有效成绩条目 <%=stat.get("scoreCount")%> 条。统计口径为「一名学生一科算一条」，未录入科目不计入分母。
        </p>
        <table>
            <tr>
                <th>科目</th><th>已录入人数</th><th>平均分</th><th>最高分</th><th>最低分</th><th>及格率</th>
            </tr>
            <% for (Map<String, Object> row : subjectStat) { %>
            <tr>
                <td><%=row.get("label")%></td>
                <td><%=row.get("scored")%></td>
                <td><%=GradeUtil.fmtScore(row.get("avg"))%></td>
                <td><%=GradeUtil.fmtScore(row.get("max"))%></td>
                <td><%=GradeUtil.fmtScore(row.get("min"))%></td>
                <td><%=GradeUtil.fmtPercent(row.get("passRate"))%></td>
            </tr>
            <% } %>
        </table>
    </div>

    <!-- ============ 录入成绩 ============ -->
    <div class="panel">
        <h2>录入 / 修改成绩</h2>
        <form action="<%=ctx%>/teacher" method="post" class="form-row">
            <input type="hidden" name="action" value="score">
            <input type="hidden" name="q" value="<%=HtmlUtil.esc(q)%>">
            <input type="hidden" name="sort" value="<%=sort%>">
            <input type="hidden" name="order" value="<%=order%>">
            <select name="sno" required>
                <option value="">-- 选择学生 --</option>
                <% for (Map<String, Object> s : allStudents) { %>
                <option value="<%=HtmlUtil.esc(s.get("sno"))%>"><%=HtmlUtil.esc(s.get("name"))%>（<%=HtmlUtil.esc(s.get("sno"))%>）</option>
                <% } %>
            </select>
            <select name="subject">
                <option value="chinese">语文</option>
                <option value="math">数学</option>
                <option value="english">英语</option>
            </select>
            <input type="number" name="score" step="0.1" min="0" max="100" placeholder="成绩 0~100" required>
            <button type="submit" class="btn">保存成绩</button>
        </form>
        <p class="hint">保存时会记录最后修改的教师与时间，用于成绩审计追溯。</p>
    </div>

    <!-- ============ 学生管理 ============ -->
    <div class="panel">
        <h2><%= editing ? "修改学生：" + HtmlUtil.esc(fName) : "新增学生" %></h2>
        <form action="<%=ctx%>/teacher" method="post" class="form-row">
            <input type="hidden" name="action" value="<%= editing ? "update" : "create" %>">
            <input type="hidden" name="q" value="<%=HtmlUtil.esc(q)%>">
            <input type="hidden" name="sort" value="<%=sort%>">
            <input type="hidden" name="order" value="<%=order%>">
            <input type="text" name="sno" placeholder="学号" maxlength="20"
                   value="<%=HtmlUtil.esc(fSno)%>" <%= editing ? "readonly" : "" %> required>
            <input type="text" name="name" placeholder="姓名" maxlength="20"
                   value="<%=HtmlUtil.esc(fName)%>" required>
            <input type="text" name="class_name" placeholder="班级" maxlength="30"
                   value="<%=HtmlUtil.esc(fClass)%>">
            <input type="password" name="password" maxlength="32"
                   placeholder="<%= editing ? "新密码（留空不改）" : "初始密码（留空=123456）" %>">
            <button type="submit" class="btn"><%= editing ? "保存修改" : "新增学生" %></button>
            <% if (editing) { %>
            <a class="btn btn-plain" href="<%=ctx%>/teacher?q=<%=qEnc%>&sort=<%=sort%>&order=<%=order%>">取消编辑</a>
            <% } %>
        </form>
        <p class="hint">学号是登录账号，创建后不可修改；密码统一以 PBKDF2 加盐哈希存储。</p>
    </div>

    <div class="panel">
        <h2>学生与成绩列表</h2>
        <form action="<%=ctx%>/teacher" method="get" class="form-row">
            <input type="text" name="q" placeholder="按学号或姓名搜索" value="<%=HtmlUtil.esc(q)%>">
            <select name="sort">
                <option value="avg" <%= "avg".equals(sort) ? "selected" : "" %>>按平均分</option>
                <option value="sno" <%= "sno".equals(sort) ? "selected" : "" %>>按学号</option>
                <option value="name" <%= "name".equals(sort) ? "selected" : "" %>>按姓名</option>
                <option value="class_name" <%= "class_name".equals(sort) ? "selected" : "" %>>按班级</option>
                <option value="chinese" <%= "chinese".equals(sort) ? "selected" : "" %>>按语文</option>
                <option value="math" <%= "math".equals(sort) ? "selected" : "" %>>按数学</option>
                <option value="english" <%= "english".equals(sort) ? "selected" : "" %>>按英语</option>
            </select>
            <select name="order">
                <option value="desc" <%= "desc".equals(order) ? "selected" : "" %>>降序</option>
                <option value="asc" <%= "asc".equals(order) ? "selected" : "" %>>升序</option>
            </select>
            <button type="submit" class="btn">搜索 / 排序</button>
            <a class="btn btn-plain" href="<%=ctx%>/teacher">重置</a>
        </form>

        <table>
            <tr>
                <th>名次</th>
                <th><a href="<%=sortLinks.get("sno")%>">学号<%=sortMarks.get("sno")%></a></th>
                <th><a href="<%=sortLinks.get("name")%>">姓名<%=sortMarks.get("name")%></a></th>
                <th><a href="<%=sortLinks.get("class_name")%>">班级<%=sortMarks.get("class_name")%></a></th>
                <th><a href="<%=sortLinks.get("chinese")%>">语文<%=sortMarks.get("chinese")%></a></th>
                <th><a href="<%=sortLinks.get("math")%>">数学<%=sortMarks.get("math")%></a></th>
                <th><a href="<%=sortLinks.get("english")%>">英语<%=sortMarks.get("english")%></a></th>
                <th><a href="<%=sortLinks.get("avg")%>">平均分<%=sortMarks.get("avg")%></a></th>
                <th>最后更新</th>
                <th>操作</th>
            </tr>
            <%
                if (students.isEmpty()) {
            %>
            <tr><td colspan="10" class="empty">没有匹配的学生，试试更换搜索条件或先新增学生。</td></tr>
            <%
                }
                for (Map<String, Object> s : students) {
                    boolean has = GradeUtil.hasScore(s);
                    String snoVal = String.valueOf(s.get("sno"));
                    String snoEnc = URLEncoder.encode(snoVal, "UTF-8");
                    Object updater = s.get("updated_by");
            %>
            <tr>
                <td><%= has ? s.get("rank") : "—" %></td>
                <td><%=HtmlUtil.esc(s.get("sno"))%></td>
                <td><%=HtmlUtil.esc(s.get("name"))%></td>
                <td><%=HtmlUtil.esc(s.get("class_name"))%></td>
                <td><%=GradeUtil.fmtScore(s.get("chinese"))%></td>
                <td><%=GradeUtil.fmtScore(s.get("math"))%></td>
                <td><%=GradeUtil.fmtScore(s.get("english"))%></td>
                <td><%= has ? GradeUtil.fmtScore(s.get("avg")) : "—" %></td>
                <td class="muted">
                    <% if (updater == null) { %>—<% } else { %>
                    <%=HtmlUtil.esc(updater)%><br><%=HtmlUtil.esc(GradeUtil.fmtTime(s.get("updated_at")))%>
                    <% } %>
                </td>
                <td class="ops">
                    <a class="btn btn-sm btn-plain" href="<%=ctx%>/teacher?edit=<%=snoEnc%><%=keep%>">编辑</a>
                    <form action="<%=ctx%>/teacher" method="post" class="inline"
                          onsubmit="return confirm('确定删除该学生及其全部成绩？此操作不可恢复。');">
                        <input type="hidden" name="action" value="delete">
                        <input type="hidden" name="sno" value="<%=HtmlUtil.esc(snoVal)%>">
                        <input type="hidden" name="q" value="<%=HtmlUtil.esc(q)%>">
                        <input type="hidden" name="sort" value="<%=sort%>">
                        <input type="hidden" name="order" value="<%=order%>">
                        <button type="submit" class="btn btn-sm btn-danger">删除</button>
                    </form>
                </td>
            </tr>
            <% } %>
        </table>
    </div>
</div>
</body>
</html>
