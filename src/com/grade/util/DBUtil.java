package com.grade.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 数据库工具类（JDBC 连接 MySQL）。
 *
 * 连接参数从 classpath 下的 jdbc.properties 读取，换机器部署只改配置不改代码；
 * 找不到配置文件时回落到教学默认值，保证示例环境开箱可跑。
 */
public class DBUtil {

    private static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/grade_db"
            + "?useUnicode=true&characterEncoding=utf8"
            + "&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "123456";

    private static final Properties CONFIG = loadConfig();

    private DBUtil() {
    }

    private static Properties loadConfig() {
        Properties props = new Properties();
        InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("jdbc.properties");
        if (in != null) {
            try {
                InputStreamReader reader = new InputStreamReader(in, "UTF-8");
                try {
                    props.load(reader);
                } finally {
                    reader.close();
                }
            } catch (IOException e) {
                throw new IllegalStateException("读取 jdbc.properties 失败", e);
            }
        }
        return props;
    }

    public static String getUrl() {
        return property("jdbc.url", DEFAULT_URL);
    }

    public static String getUser() {
        return property("jdbc.username", DEFAULT_USER);
    }

    public static String getPassword() {
        return property("jdbc.password", DEFAULT_PASSWORD);
    }

    private static String property(String key, String defaultValue) {
        String value = CONFIG.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value.trim();
    }

    /** 获取数据库连接（驱动在方法内加载，不使用静态代码块） */
    public static Connection getConnection() {
        loadDriver(property("jdbc.driver", DEFAULT_DRIVER));
        try {
            return DriverManager.getConnection(getUrl(), getUser(), getPassword());
        } catch (SQLException e) {
            throw new IllegalStateException("数据库连接失败，请检查 MySQL 服务与 jdbc.properties 配置", e);
        }
    }

    private static void loadDriver(String driver) {
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            try {
                // 兼容 MySQL 5.x 驱动
                Class.forName("com.mysql.jdbc.Driver");
            } catch (ClassNotFoundException ex) {
                throw new IllegalStateException("未找到 MySQL 驱动，请把驱动 jar 放入 WEB-INF/lib", ex);
            }
        }
    }

    /** 通用查询：结果集转成 List&lt;Map&lt;列名, 值&gt;&gt; */
    public static List<Map<String, Object>> query(String sql, Object... params) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        Connection conn = getConnection();
        try {
            PreparedStatement ps = conn.prepareStatement(sql);
            try {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                ResultSet rs = ps.executeQuery();
                try {
                    ResultSetMetaData md = rs.getMetaData();
                    int cols = md.getColumnCount();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<String, Object>();
                        for (int i = 1; i <= cols; i++) {
                            row.put(md.getColumnLabel(i), rs.getObject(i));
                        }
                        list.add(row);
                    }
                } finally {
                    closeQuietly(rs);
                }
            } finally {
                closeQuietly(ps);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询失败：" + sql, e);
        } finally {
            closeQuietly(conn);
        }
        return list;
    }

    /** 通用更新（增/删/改），返回受影响行数 */
    public static int update(String sql, Object... params) {
        Connection conn = getConnection();
        int rows;
        try {
            PreparedStatement ps = conn.prepareStatement(sql);
            try {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                rows = ps.executeUpdate();
            } finally {
                closeQuietly(ps);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("更新失败：" + sql, e);
        } finally {
            closeQuietly(conn);
        }
        return rows;
    }

    /** 释放资源（保留旧签名，便于外部调用） */
    public static void close(Connection conn, Statement stmt, ResultSet rs) {
        closeQuietly(rs);
        closeQuietly(stmt);
        closeQuietly(conn);
    }

    private static void closeQuietly(AutoCloseable resource) {
        if (resource != null) {
            try {
                resource.close();
            } catch (Exception ignored) {
                // 关闭异常不影响主流程
            }
        }
    }
}
