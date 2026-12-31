<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List, java.util.Map" %>
<%@ page import="com.grade.util.GradeUtil, com.grade.util.HtmlUtil" %>
<%
    String ctx = request.getContextPath();
    Map<String, Object> me = (Map<String, Object>) request.getAttribute("me");
    Map<String, Object> classStat = (Map<String, Object>) request.getAttribute("classStat");
    List<Map<String, Object>> subjectStat = (List<Map<String, Object>>) request.getAttribute("subjectStat");
    Object avgObj = request.getAttribute("avg");
    Object rankObj = request.getAttribute("rank");
    Boolean hasScoreObj = (Boolean) request.getAttribute("hasScore");
    if (me == null || avgObj == null || rankObj == null || classStat == null) {
        response.sendRedirect(ctx + "/login.jsp?denied=1");
        return;
    }
    boolean hasScore = hasScoreObj != null && hasScoreObj.booleanValue();
    double avg = ((Number) avgObj).doubleValue();
    int rank = ((Number) rankObj).intValue();
%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>我的成绩 - 班级学生成绩管理系统</title>
    <link rel="stylesheet" href="<%=ctx%>/css/style.css">
</head>
<body>
<div class="container">
    <div class="topbar">
        <span class="title">班级学生成绩管理系统</span>
        <span class="user">学生：<%=HtmlUtil.esc(session.getAttribute("realname"))%></span>
        <a class="btn btn-plain" href="<%=ctx%>/login?action=logout">退出登录</a>
    </div>

    <div class="stats">
        <div class="stat">
            <div class="label">我的平均分</div>
            <div class="value"><%= hasScore ? GradeUtil.fmtScore(avg) : "—" %></div>
        </div>
        <div class="stat">
            <div class="label">我的名次</div>
            <div class="value"><%= hasScore ? "第 " + rank + " 名" : "—" %></div>
        </div>
        <div class="stat">
            <div class="label">班级平均分</div>
            <div class="value"><%=GradeUtil.fmtScore(classStat.get("avg"))%></div>
        </div>
    </div>

    <div class="panel">
        <h2>我的成绩（<%=HtmlUtil.esc(me.get("name"))%> · <%=HtmlUtil.esc(me.get("sno"))%> · <%=HtmlUtil.esc(me.get("class_name"))%>）</h2>
        <table>
            <tr><th>科目</th><th>我的成绩</th><th>班级平均</th><th>班级最高</th><th>与班级平均对比</th></tr>
            <%
                for (int i = 0; i < GradeUtil.SUBJECTS.length; i++) {
                    Object mine = me.get(GradeUtil.SUBJECTS[i]);
                    Map<String, Object> sub = subjectStat.get(i);
                    String diffText = "—";
                    String diffClass = "";
                    if (mine != null) {
                        double diff = GradeUtil.round1(((Number) mine).doubleValue()
                                - ((Number) sub.get("avg")).doubleValue());
                        diffText = (diff > 0 ? "+" : "") + GradeUtil.fmtScore(Double.valueOf(diff));
                        diffClass = diff >= 0 ? "up" : "down";
                    }
            %>
            <tr>
                <td><%=sub.get("label")%></td>
                <td><%=GradeUtil.fmtScore(mine)%></td>
                <td><%=GradeUtil.fmtScore(sub.get("avg"))%></td>
                <td><%=GradeUtil.fmtScore(sub.get("max"))%></td>
                <td class="<%=diffClass%>"><%=diffText%></td>
            </tr>
            <% } %>
        </table>
        <p class="hint">
            平均分只统计已录入科目；名次按原始平均分计算，同分并列并跳号。
            班级平均分基于全班已录入的成绩条目统计。
        </p>
    </div>

    <div class="panel">
        <h2>成绩更新时间</h2>
        <p class="hint">
            最后修改人：<%=HtmlUtil.esc(me.get("updated_by") == null ? "—" : me.get("updated_by"))%>
            　最后修改时间：<%=HtmlUtil.esc(GradeUtil.fmtTime(me.get("updated_at")))%>
        </p>
    </div>
</div>
</body>
</html>
