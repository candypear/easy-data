package com.easydata.datasource;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * 直连隔离驱动 DataSource 包装器（供 HikariCP 通过 setDataSource 使用，彻底绕开 DriverManager）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class IsolatedDriverDataSource implements DataSource {

    private final DriverShim driverShim;
    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final Map<String, String> extraProperties;
    private PrintWriter logWriter;
    private int loginTimeout = 10;

    public IsolatedDriverDataSource(DriverShim driverShim,
                                    String jdbcUrl,
                                    String username,
                                    String password,
                                    Map<String, String> extraProperties) {
        this.driverShim = driverShim;
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        this.extraProperties = extraProperties;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return getConnection(this.username, this.password);
    }

    @Override
    public Connection getConnection(String user, String pwd) throws SQLException {
        Properties props = new Properties();
        if (extraProperties != null) {
            for (Map.Entry<String, String> entry : extraProperties.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    props.setProperty(entry.getKey(), entry.getValue());
                }
            }
        }
        if (user != null) {
            props.setProperty("user", user);
        }
        if (pwd != null) {
            props.setProperty("password", pwd);
        }
        Connection conn = driverShim.connect(jdbcUrl, props);
        if (conn == null) {
            throw new SQLException("驱动无法识别该 JDBC URL：" + jdbcUrl);
        }
        return conn;
    }

    @Override
    public PrintWriter getLogWriter() {
        return logWriter;
    }

    @Override
    public void setLogWriter(PrintWriter out) {
        this.logWriter = out;
    }

    @Override
    public void setLoginTimeout(int seconds) {
        this.loginTimeout = seconds;
    }

    @Override
    public int getLoginTimeout() {
        return loginTimeout;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return driverShim.getParentLogger();
    }

    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        throw new SQLException("Unsupported unwrap target: " + iface.getName());
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) {
        return iface.isInstance(this);
    }
}
