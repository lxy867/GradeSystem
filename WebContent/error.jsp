<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>系统异常 - 班级学生成绩管理系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<div class="container">
    <div class="panel">
        <h2>系统异常</h2>
        <p class="msg">数据库访问失败或操作未完成，请检查 MySQL 是否已启动、DBUtil 账号密码是否正确、驱动 jar 是否已放入 WEB-INF/lib，然后重试。</p>
        <p><a class="btn" href="${pageContext.request.contextPath}/login.jsp">返回登录页</a></p>
    </div>
</div>
</body>
</html>
