package com.grade.servlet;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.grade.util.DBUtil;
import com.grade.util.GradeUtil;
import com.grade.util.PasswordUtil;

/**
 * 教师控制器。
 *
 * GET  /teacher            查看全班成绩、统计报表、搜索与排序
 * POST /teacher action=score   录入或修改单科成绩（带审计字段）
 * POST /teacher action=create  新增学生
 * POST /teacher action=update  修改学生信息 / 重置密码
 * POST /teacher action=delete  删除学生
 */
public class TeacherServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 可排序字段白名单 */
    private static final String[] SORT_KEYS = {
            "sno", "name", "class_name", "chinese", "math", "english", "avg"
    };

    /** 操作结果消息白名单：只允许这些文案回显，避免 URL 参数注入任意文本 */
    private static final Map<String, String> MESSAGES = new LinkedHashMap<String, String>();

    static {
        MESSAGES.put("录入成功", "ok");
        MESSAGES.put("新增成功", "ok");
        MESSAGES.put("修改成功", "ok");
        MESSAGES.put("删除成功", "ok");
        MESSAGES.put("成绩格式不正确", "err");
        MESSAGES.put("成绩需在 0~100 之间", "err");
        MESSAGES.put("科目不合法", "err");
        MESSAGES.put("未找到该学生", "err");
        MESSAGES.put("学号和姓名不能为空", "err");
        MESSAGES.put("学号已存在", "err");
        MESSAGES.put("学号长度需在 1~20 个字符", "err");
        MESSAGES.put("姓名长度需在 1~20 个字符", "err");
        MESSAGES.put("班级长度不能超过 30 个字符", "err");
        MESSAGES.put("密码长度需在 6~32 个字符", "err");
        MESSAGES.put("录入失败，请检查输入", "err");
        MESSAGES.put("无效操作", "err");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"teacher".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }

        String q = trim(req.getParameter("q"));
        String sort = safeSort(req.getParameter("sort"));
        String order = safeOrder(req.getParameter("order"));
        String edit = trim(req.getParameter("edit"));

        List<Map<String, Object>> all = DBUtil.query("SELECT * FROM student");
        GradeUtil.fillRank(all);

        // 统计口径基于全班，不受搜索条件影响
        req.setAttribute("allStudents", all);
        req.setAttribute("stat", GradeUtil.classStat(all));
        req.setAttribute("subjectStat", GradeUtil.subjectStat(all));

        List<Map<String, Object>> view = filter(all, q);
        sortList(view, sort, ascOrder(order));

        req.setAttribute("students", view);
        req.setAttribute("editStudent", find(all, edit));
        req.setAttribute("q", q);
        req.setAttribute("qEnc", encode(q));
        req.setAttribute("sort", sort);
        req.setAttribute("order", order);
        req.setAttribute("sortLinks", buildSortLinks(req.getContextPath(), encode(q), sort, order));
        req.setAttribute("sortMarks", buildSortMarks(sort, order));

        String raw = req.getParameter("msg");
        if (raw != null && MESSAGES.containsKey(raw)) {
            req.setAttribute("msg", raw);
            req.setAttribute("msgLevel", MESSAGES.get(raw));
        }

        req.getRequestDispatcher("/teacher.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession(false);
        if (session == null || !"teacher".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }

        String action = trim(req.getParameter("action"));
        Result result;
        if ("score".equals(action)) {
            result = saveScore(req, String.valueOf(session.getAttribute("username")));
        } else if ("create".equals(action)) {
            result = createStudent(req);
        } else if ("update".equals(action)) {
            result = updateStudent(req);
        } else if ("delete".equals(action)) {
            result = deleteStudent(req);
        } else {
            result = new Result("无效操作");
        }

        StringBuilder url = new StringBuilder(req.getContextPath());
        url.append("/teacher?msg=").append(encode(result.message))
                .append("&q=").append(encode(trim(req.getParameter("q"))))
                .append("&sort=").append(safeSort(req.getParameter("sort")))
                .append("&order=").append(safeOrder(req.getParameter("order")));
        resp.sendRedirect(url.toString());
    }

    /* ==================== 业务处理 ==================== */

    /** 录入 / 修改单科成绩 */
    private Result saveScore(HttpServletRequest req, String operator) {
        String sno = trim(req.getParameter("sno"));
        String subject = trim(req.getParameter("subject"));

        if (sno.isEmpty()) {
            return new Result("未找到该学生");
        }
        if (!GradeUtil.isSubject(subject)) {
            return new Result("科目不合法");
        }
        Double score = parseScore(req.getParameter("score"));
        if (score == null) {
            return new Result("成绩格式不正确");
        }
        if (score.doubleValue() < 0 || score.doubleValue() > 100) {
            return new Result("成绩需在 0~100 之间");
        }
        // 列名已在白名单内校验，拼接安全；同时写入审计字段
        int rows;
        try {
            rows = DBUtil.update(
                    "UPDATE student SET " + subject + " = ?, updated_by = ?, updated_at = NOW() WHERE sno = ?",
                    score, operator, sno);
        } catch (RuntimeException e) {
            return new Result("录入失败，请检查输入");
        }
        return new Result(rows > 0 ? "录入成功" : "未找到该学生");
    }

    /** 新增学生 */
    private Result createStudent(HttpServletRequest req) {
        String sno = trim(req.getParameter("sno"));
        String name = trim(req.getParameter("name"));
        String className = trim(req.getParameter("class_name"));
        String password = trim(req.getParameter("password"));

        if (sno.isEmpty() || name.isEmpty()) {
            return new Result("学号和姓名不能为空");
        }
        if (sno.length() > 20) {
            return new Result("学号长度需在 1~20 个字符");
        }
        if (name.length() > 20) {
            return new Result("姓名长度需在 1~20 个字符");
        }
        if (className.length() > 30) {
            return new Result("班级长度不能超过 30 个字符");
        }
        if (password.isEmpty()) {
            password = "123456";
        } else if (password.length() < 6 || password.length() > 32) {
            return new Result("密码长度需在 6~32 个字符");
        }
        if (!DBUtil.query("SELECT sno FROM student WHERE sno = ?", sno).isEmpty()) {
            return new Result("学号已存在");
        }
        DBUtil.update("INSERT INTO student (sno, name, password, class_name) VALUES (?, ?, ?, ?)",
                sno, name, PasswordUtil.hash(password), className);
        return new Result("新增成功");
    }

    /** 修改学生信息；密码留空表示不修改 */
    private Result updateStudent(HttpServletRequest req) {
        String sno = trim(req.getParameter("sno"));
        String name = trim(req.getParameter("name"));
        String className = trim(req.getParameter("class_name"));
        String password = trim(req.getParameter("password"));

        if (sno.isEmpty()) {
            return new Result("未找到该学生");
        }
        if (name.isEmpty()) {
            return new Result("学号和姓名不能为空");
        }
        if (name.length() > 20) {
            return new Result("姓名长度需在 1~20 个字符");
        }
        if (className.length() > 30) {
            return new Result("班级长度不能超过 30 个字符");
        }
        int rows = DBUtil.update("UPDATE student SET name = ?, class_name = ? WHERE sno = ?",
                name, className, sno);
        if (rows == 0) {
            return new Result("未找到该学生");
        }
        if (!password.isEmpty()) {
            if (password.length() < 6 || password.length() > 32) {
                return new Result("密码长度需在 6~32 个字符");
            }
            DBUtil.update("UPDATE student SET password = ? WHERE sno = ?",
                    PasswordUtil.hash(password), sno);
        }
        return new Result("修改成功");
    }

    /** 删除学生（连同成绩一起删除） */
    private Result deleteStudent(HttpServletRequest req) {
        String sno = trim(req.getParameter("sno"));
        if (sno.isEmpty()) {
            return new Result("未找到该学生");
        }
        int rows = DBUtil.update("DELETE FROM student WHERE sno = ?", sno);
        return new Result(rows > 0 ? "删除成功" : "未找到该学生");
    }

    /* ==================== 列表处理 ==================== */

    private List<Map<String, Object>> filter(List<Map<String, Object>> all, String keyword) {
        if (keyword.isEmpty()) {
            return new ArrayList<Map<String, Object>>(all);
        }
        String key = keyword.toLowerCase(Locale.ROOT);
        List<Map<String, Object>> view = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : all) {
            String sno = String.valueOf(row.get("sno")).toLowerCase(Locale.ROOT);
            String name = String.valueOf(row.get("name")).toLowerCase(Locale.ROOT);
            if (sno.contains(key) || name.contains(key)) {
                view.add(row);
            }
        }
        return view;
    }

    /**
     * 排序：avg 用未四舍五入的原始平均分，单科用数据库原始值；
     * 空成绩（未录入）始终排最后。
     */
    private void sortList(List<Map<String, Object>> list, final String sort, final boolean asc) {
        final boolean numeric = !"sno".equals(sort) && !"name".equals(sort) && !"class_name".equals(sort);
        final String column = "avg".equals(sort) ? "avgRaw" : sort;
        list.sort(new java.util.Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                if (numeric) {
                    Double va = number(a.get(column));
                    Double vb = number(b.get(column));
                    if (va == null && vb == null) {
                        return 0;
                    }
                    if (va == null) {
                        return 1;
                    }
                    if (vb == null) {
                        return -1;
                    }
                    return asc ? Double.compare(va.doubleValue(), vb.doubleValue())
                            : Double.compare(vb.doubleValue(), va.doubleValue());
                }
                String va = String.valueOf(a.get(column));
                String vb = String.valueOf(b.get(column));
                return asc ? va.compareTo(vb) : vb.compareTo(va);
            }
        });
    }

    private Double number(Object value) {
        if (value == null) {
            return null;
        }
        return Double.valueOf(((Number) value).doubleValue());
    }

    private Map<String, Object> find(List<Map<String, Object>> all, String sno) {
        if (sno.isEmpty()) {
            return null;
        }
        for (Map<String, Object> row : all) {
            if (sno.equals(String.valueOf(row.get("sno")))) {
                return row;
            }
        }
        return null;
    }

    private Map<String, String> buildSortLinks(String contextPath, String qEnc, String sort, String order) {
        Map<String, String> links = new LinkedHashMap<String, String>();
        for (String key : SORT_KEYS) {
            String next = (key.equals(sort) && "desc".equals(order)) ? "asc" : "desc";
            links.put(key, contextPath + "/teacher?q=" + qEnc + "&sort=" + key + "&order=" + next);
        }
        return links;
    }

    private Map<String, String> buildSortMarks(String sort, String order) {
        Map<String, String> marks = new LinkedHashMap<String, String>();
        for (String key : SORT_KEYS) {
            if (key.equals(sort)) {
                marks.put(key, "desc".equals(order) ? " ▼" : " ▲");
            } else {
                marks.put(key, "");
            }
        }
        return marks;
    }

    /* ==================== 参数处理 ==================== */

    private String safeSort(String sort) {
        if (sort != null) {
            for (String key : SORT_KEYS) {
                if (key.equals(sort)) {
                    return key;
                }
            }
        }
        return "avg";
    }

    private boolean ascOrder(String order) {
        return "asc".equals(safeOrder(order));
    }

    private String safeOrder(String order) {
        return "asc".equals(order) ? "asc" : "desc";
    }

    private Double parseScore(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String encode(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    /** 操作结果：消息文案 + 级别（级别由 MESSAGES 白名单决定） */
    private static final class Result {
        private final String message;

        private Result(String message) {
            this.message = message;
        }
    }
}
