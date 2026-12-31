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
import com.grade.util.GradeUtil;

/**
 * 学生控制器：查看本人三科成绩、平均分、名次，以及班级平均分对照。
 */
public class StudentServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"student".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }

        String sno = String.valueOf(session.getAttribute("sno"));
        List<Map<String, Object>> rows = DBUtil.query(
                "SELECT * FROM student WHERE sno = ?", sno);
        if (rows.isEmpty()) {
            session.invalidate();
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }
        Map<String, Object> me = rows.get(0);

        List<Map<String, Object>> all = DBUtil.query("SELECT * FROM student");
        GradeUtil.fillRank(all);
        int rank = 0;
        for (Map<String, Object> row : all) {
            if (sno.equals(String.valueOf(row.get("sno")))) {
                rank = ((Number) row.get("rank")).intValue();
                break;
            }
        }

        req.setAttribute("me", me);
        req.setAttribute("rank", Integer.valueOf(rank));
        req.setAttribute("avg", Double.valueOf(GradeUtil.displayAvg(me)));
        req.setAttribute("hasScore", Boolean.valueOf(GradeUtil.hasScore(me)));
        req.setAttribute("classStat", GradeUtil.classStat(all));
        req.setAttribute("subjectStat", GradeUtil.subjectStat(all));
        req.getRequestDispatcher("/student.jsp").forward(req, resp);
    }
}
