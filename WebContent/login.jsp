<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.grade.util.HtmlUtil" %>
<%
    String roleValue = (String) request.getAttribute("role");
    String usernameValue = (String) request.getAttribute("username");
    if (roleValue == null) {
        roleValue = "student";
    }
%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>登录 - 班级学生成绩管理系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="login-body">
<div class="login-box">
    <h1>班级学生成绩管理系统</h1>
    <form action="${pageContext.request.contextPath}/login" method="post">
        <select name="role">
            <option value="student" <%= "student".equals(roleValue) ? "selected" : "" %>>学生</option>
            <option value="teacher" <%= "teacher".equals(roleValue) ? "selected" : "" %>>教师</option>
        </select>
        <input type="text" name="username" placeholder="账号（学生=学号，教师=工号）"
               value="<%=HtmlUtil.esc(usernameValue)%>" required>
        <input type="password" name="password" placeholder="密码" required>
        <button type="submit">登 录</button>
    </form>
    <%
        String msg = (String) request.getAttribute("msg");
        if (msg == null && request.getParameter("denied") != null) {
            msg = "请先用对应身份登录后再访问";
        }
    %>
    <% if (msg != null) { %>
        <div class="msg err"><%=HtmlUtil.esc(msg)%></div>
    <% } %>
    <div class="tip">
        教师 t001 / 123456　|　学生 2021001 / 123456<br>
        密码以 PBKDF2 加盐哈希存储，数据库不保存明文
    </div>
</div>
</body>
</html>
