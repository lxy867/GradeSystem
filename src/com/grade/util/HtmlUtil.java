package com.grade.util;

/**
 * HTML 转义工具：所有来自数据库或请求参数的文本输出到页面前都要经过这里，
 * 避免学生姓名、班级等字段里的 &lt;script&gt; 被浏览器当成代码执行。
 */
public final class HtmlUtil {

    private HtmlUtil() {
    }

    public static String esc(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&#39;");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }
}
