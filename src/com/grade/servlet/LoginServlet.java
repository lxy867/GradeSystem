package com.grade.servlet;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.grade.util.DBUtil;
import com.grade.util.PasswordUtil;

/**
 * 登录 / 退出控制器。
 *
 * 密码校验走 PasswordUtil：库中存的是 PBKDF2 加盐哈希；
 * 若命中历史明文密码，登录成功后立即改写为哈希值，完成平滑升级。
 */
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("logout".equals(req.getParameter("action"))) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.invalidate();
            }
        }
        resp.sendRedirect(req.getContextPath() + "/login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String role = req.getParameter("role");
        String username = trim(req.getParameter("username"));
        String password = req.getParameter("password");

        if (username.isEmpty() || password == null || password.isEmpty()) {
            fail(req, resp, "请输入账号和密码");
            return;
        }

        if ("teacher".equals(role)) {
            List<Map<String, Object>> rows = DBUtil.query(
                    "SELECT * FROM teacher WHERE username = ?", username);
            if (!rows.isEmpty() && check(rows.get(0), "password", password)) {
                Map<String, Object> teacher = rows.get(0);
                upgradeIfPlain("teacher", "username", username, password, teacher.get("password"));
                HttpSession session = req.getSession();
                session.setAttribute("role", "teacher");
                session.setAttribute("username", teacher.get("username"));
                session.setAttribute("realname", teacher.get("realname"));
                resp.sendRedirect(req.getContextPath() + "/teacher");
                return;
            }
        } else if ("student".equals(role)) {
            List<Map<String, Object>> rows = DBUtil.query(
                    "SELECT * FROM student WHERE sno = ?", username);
            if (!rows.isEmpty() && check(rows.get(0), "password", password)) {
                Map<String, Object> student = rows.get(0);
                upgradeIfPlain("student", "sno", username, password, student.get("password"));
                HttpSession session = req.getSession();
                session.setAttribute("role", "student");
                session.setAttribute("sno", student.get("sno"));
                session.setAttribute("realname", student.get("name"));
                resp.sendRedirect(req.getContextPath() + "/student");
                return;
            }
        }

        fail(req, resp, "账号、密码或身份错误");
    }

    private boolean check(Map<String, Object> row, String column, String password) {
        Object stored = row.get(column);
        return stored != null && PasswordUtil.matches(password, String.valueOf(stored));
    }

    /** 库中仍是明文密码时，登录成功后自动升级为哈希 */
    private void upgradeIfPlain(String table, String keyColumn, String key,
                                String rawPassword, Object storedPassword) {
        if (storedPassword == null || PasswordUtil.isHashed(String.valueOf(storedPassword))) {
            return;
        }
        DBUtil.update("UPDATE " + table + " SET password = ? WHERE " + keyColumn + " = ?",
                PasswordUtil.hash(rawPassword), key);
    }

    private void fail(HttpServletRequest req, HttpServletResponse resp, String message)
            throws ServletException, IOException {
        req.setAttribute("msg", message);
        req.setAttribute("role", req.getParameter("role"));
        req.setAttribute("username", trim(req.getParameter("username")));
        req.getRequestDispatcher("/login.jsp").forward(req, resp);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
