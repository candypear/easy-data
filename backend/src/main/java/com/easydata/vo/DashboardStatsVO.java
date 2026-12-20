package com.easydata.vo;

import java.io.Serializable;
import java.util.List;

/**
 * 工作台统计看板视图对象（完全对齐前端 DashboardStats 契约）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DashboardStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<KpiItem> kpis;
    private TrendSeries trend;
    private List<ChannelItem> channels;
    private List<TodoItem> todos;

    public List<KpiItem> getKpis() {
        return kpis;
    }

    public void setKpis(List<KpiItem> kpis) {
        this.kpis = kpis;
    }

    public TrendSeries getTrend() {
        return trend;
    }

    public void setTrend(TrendSeries trend) {
        this.trend = trend;
    }

    public List<ChannelItem> getChannels() {
        return channels;
    }

    public void setChannels(List<ChannelItem> channels) {
        this.channels = channels;
    }

    public List<TodoItem> getTodos() {
        return todos;
    }

    public void setTodos(List<TodoItem> todos) {
        this.todos = todos;
    }

    public static class KpiItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private String title;
        private long value;
        private String prefix;
        private String trend;
        private String trendType;
        private String trendLabel;
        private String icon;
        private String tone;

        public KpiItem() {
        }

        public KpiItem(String title, long value, String prefix, String trend,
                       String trendType, String trendLabel, String icon, String tone) {
            this.title = title;
            this.value = value;
            this.prefix = prefix;
            this.trend = trend;
            this.trendType = trendType;
            this.trendLabel = trendLabel;
            this.icon = icon;
            this.tone = tone;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public long getValue() {
            return value;
        }

        public void setValue(long value) {
            this.value = value;
        }

        public String getPrefix() {
            return prefix;
        }

        public void setPrefix(String prefix) {
            this.prefix = prefix;
        }

        public String getTrend() {
            return trend;
        }

        public void setTrend(String trend) {
            this.trend = trend;
        }

        public String getTrendType() {
            return trendType;
        }

        public void setTrendType(String trendType) {
            this.trendType = trendType;
        }

        public String getTrendLabel() {
            return trendLabel;
        }

        public void setTrendLabel(String trendLabel) {
            this.trendLabel = trendLabel;
        }

        public String getIcon() {
            return icon;
        }

        public void setIcon(String icon) {
            this.icon = icon;
        }

        public String getTone() {
            return tone;
        }

        public void setTone(String tone) {
            this.tone = tone;
        }
    }

    public static class TrendSeries implements Serializable {

        private static final long serialVersionUID = 1L;

        private List<String> dates;
        private List<Long> visits;
        private List<Long> orders;

        public List<String> getDates() {
            return dates;
        }

        public void setDates(List<String> dates) {
            this.dates = dates;
        }

        public List<Long> getVisits() {
            return visits;
        }

        public void setVisits(List<Long> visits) {
            this.visits = visits;
        }

        public List<Long> getOrders() {
            return orders;
        }

        public void setOrders(List<Long> orders) {
            this.orders = orders;
        }
    }

    public static class ChannelItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private String name;
        private long value;

        public ChannelItem() {
        }

        public ChannelItem(String name, long value) {
            this.name = name;
            this.value = value;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public long getValue() {
            return value;
        }

        public void setValue(long value) {
            this.value = value;
        }
    }

    public static class TodoItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private String id;
        private String name;
        private String type;
        private String status;
        private String tone;
        private String time;
        private String path;

        public TodoItem() {
        }

        public TodoItem(String id, String name, String type, String status, String tone, String time, String path) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.status = status;
            this.tone = tone;
            this.time = time;
            this.path = path;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getTone() {
            return tone;
        }

        public void setTone(String tone) {
            this.tone = tone;
        }

        public String getTime() {
            return time;
        }

        public void setTime(String time) {
            this.time = time;
        }

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }
    }
}
