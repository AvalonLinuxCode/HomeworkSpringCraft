package com.eduplatform.mapper;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.StreamUtils;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Ring B 集成测试基类：连真实 PostgreSQL 18（独立库 {@code edu_platform_test}）。
 *
 * <p>连接参数见 {@code src/test/resources/application-it.yml}，可用
 * {@code TEST_DB_URL} / {@code TEST_DB_USER} / {@code TEST_DB_PASSWORD} 覆盖。
 * 每个用例前整段重放 {@code schema.sql}（其中 {@code $$} 函数体不能按分号切分，
 * 必须整段交给服务端解析），确保用例之间互不干扰；DDL 自带 DROP + 种子数据，
 * 断言若涉及全局计数需显式考虑种子行。
 *
 * <p>本类同时提供少量 JDBC 标量查询助手：集成测试里「按业务键定位种子行」「核对
 * 数据库侧真实存储值」是高频动作，直接查库比给每个 Mapper 增加仅测试用的方法更诚实。
 */
@ActiveProfiles("it")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
abstract class AbstractMapperIT {

    @Autowired
    protected DataSource dataSource;

    @BeforeEach
    void applySchema() throws Exception {
        String ddl = StreamUtils.copyToString(
                new ClassPathResource("schema.sql").getInputStream(), StandardCharsets.UTF_8);
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute(ddl);
        }
    }

    /** 单行单列 {@code long}；无行或 SQL NULL 说明测试数据缺失，直接失败。 */
    protected long queryLong(String sql, Object... args) {
        Long value = queryNullableLong(sql, args);
        if (value == null) {
            throw new IllegalStateException("查询结果为空: " + sql);
        }
        return value;
    }

    /** 单行单列可空 {@code Long}（SQL NULL 返回 null，无行同样视为数据缺失）。 */
    protected Long queryNullableLong(String sql, Object... args) {
        return queryScalar(sql, rs -> {
            long value = rs.getLong(1);
            return rs.wasNull() ? null : value;
        }, args);
    }

    /** 单行单列可空字符串。 */
    protected String queryString(String sql, Object... args) {
        return queryScalar(sql, rs -> rs.getString(1), args);
    }

    /** 单行单列可空 {@link BigDecimal}。 */
    protected BigDecimal queryBigDecimal(String sql, Object... args) {
        return queryScalar(sql, rs -> rs.getBigDecimal(1), args);
    }

    /** 单行单列可空时间戳。 */
    protected OffsetDateTime queryTimestamp(String sql, Object... args) {
        return queryScalar(sql, rs -> rs.getObject(1, OffsetDateTime.class), args);
    }

    /** 单列多行 {@code long} 列表（按 SQL 的 ORDER BY 原样返回）。 */
    protected List<Long> queryLongs(String sql, Object... args) {
        List<Long> values = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, args);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    values.add(rs.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询失败: " + sql, e);
        }
        return values;
    }

    /** 执行 UPDATE / INSERT / DELETE，返回影响行数。 */
    protected int executeUpdate(String sql, Object... args) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, args);
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新失败: " + sql, e);
        }
    }

    private <T> T queryScalar(String sql, ResultSetReader<T> reader, Object... args) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, args);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("查询无结果: " + sql);
                }
                return reader.read(rs);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询失败: " + sql, e);
        }
    }

    private void bind(PreparedStatement statement, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            statement.setObject(i + 1, args[i]);
        }
    }

    /** 单列结果读取器；允许抛出 {@link SQLException} 以保持 JDBC 语义。 */
    @FunctionalInterface
    private interface ResultSetReader<T> {
        T read(ResultSet rs) throws SQLException;
    }
}
