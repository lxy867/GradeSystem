package com.grade.filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig config) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (isPublic(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        String role = (session == null) ? null : (String) session.getAttribute("role");

        if (role == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }
        if (path.startsWith("/teacher") && !"teacher".equals(role)) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }
        // 成绩导出同样只允许教师访问
        if (path.startsWith("/export") && !"teacher".equals(role)) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }
        if (path.startsWith("/student") && !"student".equals(role)) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp?denied=1");
            return;
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }

    private boolean isPublic(String path) {
        return path.equals("/")
                || path.equals("/login.jsp")
                || path.equals("/login")
                || path.equals("/error.jsp")
                || path.startsWith("/css/")
                || path.equals("/favicon.ico");
    }
}
