package com.target.ydbank.e2e;

import com.target.ydbank.e2e.support.E2eAssertions;
import com.target.ydbank.e2e.support.E2eConfig;
import com.target.ydbank.e2e.support.SqlProbe;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 跨库隔离验证：确认各服务只访问自己的数据库（R-036、附录 E「跨库验证」要求）。
 * <p>
 * 分两层：
 * <ol>
 *   <li>静态校验：各服务 Flyway 脚本迁移目录互相独立，SQL 只操作本模块表前缀；数据源地址必须外部注入，不得硬编码；</li>
 *   <li>运行态校验：直连各库确认「本模块表存在、其他模块表不存在」，并确认各服务连接串指向不同数据库。</li>
 * </ol>
 * 运行态校验需要 {@code E2E_*_JDBC_URL}，未配置时仅跳过运行态断言。
 */
class CrossDatabaseIsolationE2eTest {

    /** SQL 中建表/写表/关联表语句的表名提取 */
    private static final Pattern TABLE_REF = Pattern.compile(
            "(?i)(?:create\\s+table(?:\\s+if\\s+not\\s+exists)?|insert\\s+into|alter\\s+table|delete\\s+from|join)"
                    + "\\s+\"?([a-z_][a-z0-9_]*)");

    /** 各服务允许操作的表前缀 */
    private static final Map<String, Set<String>> OWNED_PREFIXES = new LinkedHashMap<>();

    static {
        OWNED_PREFIXES.put("iam-service", Set.of("iam_"));
        OWNED_PREFIXES.put("config-service", Set.of("sys_", "plt_"));
        OWNED_PREFIXES.put("product-service", Set.of("prd_"));
        OWNED_PREFIXES.put("gateway-service", Set.of("gw_"));
    }

    @Test
    @DisplayName("跨库验证：迁移脚本互不越界、数据源外部注入、各库表归属清晰")
    void eachServiceOnlyTouchesItsOwnDatabase() {
        Path root = projectRoot();

        // 1. 静态：数据源地址必须外部注入（同一构建可部署到不同库），且迁移目录各自独立
        for (String service : OWNED_PREFIXES.keySet()) {
            String module = service.substring(0, service.indexOf('-'));
            String yml = read(root.resolve(service + "/src/main/resources/application.yml"));
            E2eAssertions.assertRule(yml.contains("${DB_URL"), "R-036 / 数据库访问规约",
                    service + " 数据源必须由外部注入（${DB_URL}）", "application.yml 未使用外部注入的数据源地址");
            E2eAssertions.assertRule(yml.contains("db/migration/" + module), "R-036 / 数据库访问规约",
                    service + " 必须只加载自身迁移目录", "未发现 db/migration/" + module);
            for (String other : OWNED_PREFIXES.keySet()) {
                if (other.equals(service)) {
                    continue;
                }
                String otherModule = other.substring(0, other.indexOf('-'));
                E2eAssertions.assertRule(!yml.contains("db/migration/" + otherModule), "R-036 / 数据库访问规约",
                        service + " 不得加载其他服务迁移目录", "出现了 db/migration/" + otherModule);
            }
        }

        // 2. 静态：迁移 SQL 只能操作本模块表前缀（禁止跨模块读写表）
        for (Map.Entry<String, Set<String>> entry : OWNED_PREFIXES.entrySet()) {
            String service = entry.getKey();
            String module = service.substring(0, service.indexOf('-'));
            Path migrationDir = root.resolve(service + "/src/main/resources/db/migration/" + module);
            List<Path> scripts;
            try (Stream<Path> stream = Files.walk(migrationDir)) {
                scripts = stream.filter(path -> path.toString().endsWith(".sql")).collect(Collectors.toList());
            } catch (IOException ex) {
                throw new IllegalStateException("读取迁移目录失败：" + migrationDir, ex);
            }
            E2eAssertions.assertRule(!scripts.isEmpty(), "R-036 / 数据库访问规约",
                    service + " 必须存在 Flyway 迁移脚本", "目录为空：" + migrationDir);
            for (Path script : scripts) {
                String sql = stripComments(read(script));
                Matcher matcher = TABLE_REF.matcher(sql);
                while (matcher.find()) {
                    String table = matcher.group(1).toLowerCase(Locale.ROOT);
                    if (table.startsWith("flyway_")) {
                        continue;
                    }
                    String prefix = entry.getValue().stream().filter(table::startsWith).findFirst().orElse(null);
                    E2eAssertions.assertRule(prefix != null, "R-036 / 数据库访问规约",
                            service + " 迁移脚本不得操作其他模块的表",
                            "脚本 " + script.getFileName() + " 操作了表 " + table
                                    + "，允许前缀=" + entry.getValue());
                }
            }
        }

        // 3. 运行态：各服务连接串必须指向不同数据库
        Map<String, String> configured = new LinkedHashMap<>();
        if (SqlProbe.configured(SqlProbe.Db.IAM)) {
            configured.put("iam", databaseName(E2eConfig.IAM_JDBC_URL));
        }
        if (SqlProbe.configured(SqlProbe.Db.CONFIG)) {
            configured.put("config", databaseName(E2eConfig.CONFIG_JDBC_URL));
        }
        if (SqlProbe.configured(SqlProbe.Db.PRODUCT)) {
            configured.put("product", databaseName(E2eConfig.PRODUCT_JDBC_URL));
        }
        if (SqlProbe.configured(SqlProbe.Db.GATEWAY)) {
            configured.put("gateway", databaseName(E2eConfig.GATEWAY_JDBC_URL));
        }
        List<String> names = new ArrayList<>(configured.values());
        E2eAssertions.assertRule(names.size() == names.stream().distinct().count(), "R-036",
                "各服务必须各用独立数据库", "配置的数据库出现重复：" + configured);

        // 4. 运行态：本模块表存在、其他模块表不存在
        if (SqlProbe.configured(SqlProbe.Db.IAM)) {
            assertExclusive(SqlProbe.Db.IAM, "iam_audit_log", "sys_user", "prd_product", "gw_access_log");
        }
        if (SqlProbe.configured(SqlProbe.Db.CONFIG)) {
            assertExclusive(SqlProbe.Db.CONFIG, "sys_user", "iam_audit_log", "prd_product", "gw_access_log");
        }
        if (SqlProbe.configured(SqlProbe.Db.PRODUCT)) {
            assertExclusive(SqlProbe.Db.PRODUCT, "prd_product", "sys_user", "iam_audit_log", "gw_access_log");
        }
        if (SqlProbe.configured(SqlProbe.Db.GATEWAY)) {
            assertExclusive(SqlProbe.Db.GATEWAY, "gw_access_log", "sys_user", "iam_audit_log", "prd_product");
        }
    }

    private void assertExclusive(SqlProbe.Db db, String ownTable, String... forbiddenTables) {
        E2eAssertions.assertRule(SqlProbe.tableExists(db, ownTable), "R-036", db + " 必须包含本模块表 " + ownTable,
                "本模块表不存在，请确认该库已执行本服务 Flyway 迁移");
        for (String forbidden : forbiddenTables) {
            E2eAssertions.assertRule(!SqlProbe.tableExists(db, forbidden), "R-036",
                    db + " 不得包含其他模块表 " + forbidden,
                    "发现跨模块表 " + forbidden + "，说明该服务连接到了其他服务的数据库");
        }
    }

    private String databaseName(String url) {
        int slash = url.lastIndexOf('/');
        String name = slash < 0 ? url : url.substring(slash + 1);
        int query = name.indexOf('?');
        return query < 0 ? name : name.substring(0, query);
    }

    private String stripComments(String sql) {
        return sql.replaceAll("(?m)--.*$", "").replaceAll("(?s)/\\*.*?\\*/", "");
    }

    private String read(Path path) {
        try {
            return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("读取文件失败：" + path, ex);
        }
    }

    /**
     * 定位项目根目录：端到端模块的父目录。
     */
    private Path projectRoot() {
        Path current = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        while (current != null) {
            Path pom = current.resolve("pom.xml");
            if (Files.exists(pom) && Files.exists(current.resolve("product-service"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未定位到项目根目录（需包含 product-service 与 pom.xml）");
    }
}
