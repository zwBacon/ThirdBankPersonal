package com.target.ydbank.e2e.support;

import org.junit.jupiter.api.Assumptions;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 只读数据库探针：用于跨库隔离与审计留痕校验。
 * <p>
 * 依据 R-036（禁止跨服务直连数据库）：生产代码禁止跨库访问，测试作为验收手段只读校验各库边界；
 * 依据 R-040（审计数据只增不改不删）：审计断言只读不写。
 */
public final class SqlProbe {

    private SqlProbe() {
    }

    /**
     * 库标识。
     */
    public enum Db {
        IAM("E2E_IAM_JDBC_URL", E2eConfig.IAM_JDBC_URL),
        CONFIG("E2E_CONFIG_JDBC_URL", E2eConfig.CONFIG_JDBC_URL),
        PRODUCT("E2E_PRODUCT_JDBC_URL", E2eConfig.PRODUCT_JDBC_URL),
        GATEWAY("E2E_GATEWAY_JDBC_URL", E2eConfig.GATEWAY_JDBC_URL);

        private final String configName;

        private final String url;

        Db(String configName, String url) {
            this.configName = configName;
            this.url = url;
        }

        public String configName() {
            return configName;
        }

        public String url() {
            return url;
        }
    }

    /**
     * 是否已配置该库连接串。
     */
    public static boolean configured(Db db) {
        return db.url() != null && !db.url().isBlank();
    }

    /**
     * 未配置连接串时终止当前用例：审计与跨库断言必须连接数据库，禁止以空结果冒充通过。
     */
    public static void requireConfigured(Db db) {
        Assumptions.assumeTrue(configured(db),
                "未配置 " + db.configName() + "，无法执行审计/跨库断言（仅跳过该断言，不影响业务链路断言）");
    }

    /**
     * 单值查询：返回首行首列，无结果返回 null。
     */
    public static Object single(Db db, String sql, Object... params) {
        List<Map<String, Object>> rows = query(db, sql, params);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        return row.isEmpty() ? null : row.values().iterator().next();
    }

    /**
     * 计数查询。
     */
    public static long count(Db db, String sql, Object... params) {
        Object value = single(db, sql, params);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    /**
     * 多行查询。
     */
    public static List<Map<String, Object>> query(Db db, String sql, Object... params) {
        try (Connection connection = DriverManager.getConnection(db.url(), E2eConfig.JDBC_USERNAME,
                E2eConfig.JDBC_PASSWORD);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                ResultSetMetaData meta = resultSet.getMetaData();
                List<Map<String, Object>> rows = new ArrayList<>();
                while (resultSet.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        row.put(meta.getColumnLabel(i).toLowerCase(), resultSet.getObject(i));
                    }
                    rows.add(row);
                }
                return rows;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("数据库只读查询失败：" + db.configName() + "，SQL=" + sql
                    + "，原因=" + ex.getMessage(), ex);
        }
    }

    /**
     * 判断某表在当前库是否存在。
     */
    public static boolean tableExists(Db db, String tableName) {
        Object value = single(db, "select to_regclass(?)", tableName);
        return value != null && !value.toString().isBlank();
    }

    /**
     * 构造「已超时」的审批任务：仅用于超时扫描用例的夹具，不修改业务代码与审计数据。
     */
    public static int execute(Db db, String sql, Object... params) {
        try (Connection connection = DriverManager.getConnection(db.url(), E2eConfig.JDBC_USERNAME,
                E2eConfig.JDBC_PASSWORD);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("数据库夹具更新失败：" + db.configName() + "，SQL=" + sql
                    + "，原因=" + ex.getMessage(), ex);
        }
    }
}
