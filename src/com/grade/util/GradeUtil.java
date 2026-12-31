package com.grade.util;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成绩计算工具。
 *
 * 关键口径：
 * 1. 排序与并列判定一律使用「未四舍五入的原始平均分」，避免 88.24 与 88.26 被
 *    都显示成 88.2 后误判为同分；展示时才保留 1 位小数。
 * 2. 班级统计按「成绩条目」统计（一名学生一科算一条），未录入的科目不计入分母。
 */
public final class GradeUtil {

    public static final String[] SUBJECTS = {"chinese", "math", "english"};
    public static final String[] SUBJECT_LABELS = {"语文", "数学", "英语"};

    /** 及格线与优秀线 */
    public static final double PASS_LINE = 60;
    public static final double EXCELLENT_LINE = 85;

    private GradeUtil() {
    }

    /** 科目列名白名单校验，防止列名被拼接进 SQL */
    public static boolean isSubject(String column) {
        if (column == null) {
            return false;
        }
        for (String s : SUBJECTS) {
            if (s.equals(column)) {
                return true;
            }
        }
        return false;
    }

    /** 已录入科目数（0~3） */
    public static int scoredCount(Map<String, Object> row) {
        int count = 0;
        for (String s : SUBJECTS) {
            if (row.get(s) != null) {
                count++;
            }
        }
        return count;
    }

    /** 是否至少录入一科 */
    public static boolean hasScore(Map<String, Object> row) {
        return scoredCount(row) > 0;
    }

    /** 原始平均分：只统计已录入科目，未做四舍五入 */
    public static double rawAvg(Map<String, Object> row) {
        double sum = 0;
        int count = 0;
        for (String s : SUBJECTS) {
            Object v = row.get(s);
            if (v != null) {
                sum += ((Number) v).doubleValue();
                count++;
            }
        }
        return count == 0 ? 0 : sum / count;
    }

    /** 展示用平均分：保留 1 位小数 */
    public static double displayAvg(Map<String, Object> row) {
        return round1(rawAvg(row));
    }

    public static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    /**
     * 为列表补齐 avgRaw / avg / scoredCount / rank 四个字段。
     * 排序规则：原始平均分从高到低；同分并列，名次跳号（1, 1, 3）。
     */
    public static void fillRank(List<Map<String, Object>> students) {
        students.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return Double.compare(rawAvg(b), rawAvg(a));
            }
        });
        int position = 0;
        int rank = 0;
        Double previous = null;
        for (Map<String, Object> row : students) {
            position++;
            double avg = rawAvg(row);
            if (previous == null || Double.compare(avg, previous.doubleValue()) != 0) {
                rank = position;
                previous = Double.valueOf(avg);
            }
            row.put("avgRaw", Double.valueOf(avg));
            row.put("avg", Double.valueOf(round1(avg)));
            row.put("scoredCount", Integer.valueOf(scoredCount(row)));
            row.put("rank", Integer.valueOf(rank));
        }
    }

    /** 班级整体统计 */
    public static Map<String, Object> classStat(List<Map<String, Object>> students) {
        List<Double> scores = new ArrayList<Double>();
        int scoredStudents = 0;
        for (Map<String, Object> row : students) {
            boolean has = false;
            for (String s : SUBJECTS) {
                Object v = row.get(s);
                if (v != null) {
                    scores.add(Double.valueOf(((Number) v).doubleValue()));
                    has = true;
                }
            }
            if (has) {
                scoredStudents++;
            }
        }
        int totalSlots = students.size() * SUBJECTS.length;

        Map<String, Object> stat = new LinkedHashMap<String, Object>();
        stat.put("studentCount", Integer.valueOf(students.size()));
        stat.put("scoredStudents", Integer.valueOf(scoredStudents));
        stat.put("scoreCount", Integer.valueOf(scores.size()));
        stat.put("avg", Double.valueOf(average(scores)));
        stat.put("max", Double.valueOf(max(scores)));
        stat.put("min", Double.valueOf(min(scores)));
        stat.put("passRate", Double.valueOf(rate(scores, PASS_LINE)));
        stat.put("excellentRate", Double.valueOf(rate(scores, EXCELLENT_LINE)));
        double fill = totalSlots == 0 ? 0 : scores.size() * 100.0 / totalSlots;
        stat.put("fillRate", Double.valueOf(round1(fill)));
        return stat;
    }

    /** 按科目统计，返回顺序与 SUBJECTS 一致 */
    public static List<Map<String, Object>> subjectStat(List<Map<String, Object>> students) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < SUBJECTS.length; i++) {
            List<Double> scores = new ArrayList<Double>();
            for (Map<String, Object> row : students) {
                Object v = row.get(SUBJECTS[i]);
                if (v != null) {
                    scores.add(Double.valueOf(((Number) v).doubleValue()));
                }
            }
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("label", SUBJECT_LABELS[i]);
            item.put("scored", Integer.valueOf(scores.size()));
            item.put("avg", Double.valueOf(average(scores)));
            item.put("max", Double.valueOf(max(scores)));
            item.put("min", Double.valueOf(min(scores)));
            item.put("passRate", Double.valueOf(rate(scores, PASS_LINE)));
            list.add(item);
        }
        return list;
    }

    /** 及格率 / 优秀率：区域内达标条目占已录入条目的百分比 */
    private static double rate(List<Double> scores, double line) {
        if (scores.isEmpty()) {
            return 0;
        }
        int hit = 0;
        for (Double score : scores) {
            if (score.doubleValue() >= line) {
                hit++;
            }
        }
        return round1(hit * 100.0 / scores.size());
    }

    private static double average(List<Double> scores) {
        if (scores.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (Double score : scores) {
            sum += score.doubleValue();
        }
        return round1(sum / scores.size());
    }

    private static double max(List<Double> scores) {
        double value = 0;
        boolean first = true;
        for (Double score : scores) {
            if (first || score.doubleValue() > value) {
                value = score.doubleValue();
                first = false;
            }
        }
        return value;
    }

    private static double min(List<Double> scores) {
        double value = 0;
        boolean first = true;
        for (Double score : scores) {
            if (first || score.doubleValue() < value) {
                value = score.doubleValue();
                first = false;
            }
        }
        return value;
    }

    /** 分数展示：null 显示「未录入」，其余保留 1 位小数 */
    public static String fmtScore(Object value) {
        if (value == null) {
            return "未录入";
        }
        return new DecimalFormat("0.0").format(((Number) value).doubleValue());
    }

    /** 百分比展示 */
    public static String fmtPercent(Object value) {
        return new DecimalFormat("0.0").format(((Number) value).doubleValue()) + "%";
    }

    /** 时间展示：兼容 java.sql.Timestamp 与字符串 */
    public static String fmtTime(Object value) {
        if (value == null) {
            return "—";
        }
        if (value instanceof java.sql.Timestamp) {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm").format((java.sql.Timestamp) value);
        }
        return String.valueOf(value);
    }
}
