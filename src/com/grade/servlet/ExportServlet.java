package com.grade.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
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
 * 成绩单导出控制器：把全班成绩导出为 CSV，可直接用 Excel 打开。
 *
 * 输出带 UTF-8 BOM，避免 Excel 打开中文乱码；名次与平均分口径与页面完全一致。
 */
public class ExportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !"teacher".equals(session.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }

        List<Map<String, Object>> students = DBUtil.query("SELECT * FROM student");
        GradeUtil.fillRank(students);

        String fileName = "成绩单-" + new SimpleDateFormat("yyyyMMdd-HHmm").format(new Date()) + ".csv";
        String encodedName = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20");
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition",
                "attachment; filename=\"" + encodedName + "\"; filename*=UTF-8''" + encodedName);

        PrintWriter out = resp.getWriter();
        out.write('\uFEFF');
        out.println("名次,学号,姓名,班级,语文,数学,英语,平均分,已录入科目数,最后更新人,最后更新时间");
        for (Map<String, Object> row : students) {
            boolean hasScore = GradeUtil.hasScore(row);
            StringBuilder line = new StringBuilder();
            line.append(hasScore ? String.valueOf(row.get("rank")) : "—").append(',');
            line.append(cell(row.get("sno"))).append(',');
            line.append(cell(row.get("name"))).append(',');
            line.append(cell(row.get("class_name"))).append(',');
            for (String subject : GradeUtil.SUBJECTS) {
                line.append(row.get(subject) == null ? "未录入" : GradeUtil.fmtScore(row.get(subject))).append(',');
            }
            line.append(hasScore ? GradeUtil.fmtScore(row.get("avg")) : "—").append(',');
            line.append(row.get("scoredCount")).append(',');
            line.append(cell(row.get("updated_by") == null ? "—" : row.get("updated_by"))).append(',');
            line.append(cell(GradeUtil.fmtTime(row.get("updated_at"))));
            out.println(line.toString());
        }
        out.flush();
    }

    /** CSV 单元格：含逗号、引号、换行时用双引号包裹并转义内部引号 */
    private String cell(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.indexOf(',') >= 0 || text.indexOf('"') >= 0
                || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
