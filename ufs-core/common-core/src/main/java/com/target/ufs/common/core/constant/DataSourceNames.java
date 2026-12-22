package com.target.ufs.common.core.constant;

/**
 * 多数据源名常量（B8 新建，为未来扩库预留）。
 *
 * <p>当前产品中心单库（{@link #PDC}），其余为未来模块预留；
 * 引入 {@code dynamic-datasource} 后，Mapper 层 {@code @DS(DataSourceNames.XXX)} 使用。</p>
 *
 * @author ufs-core
 */
public final class DataSourceNames {

    private DataSourceNames() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /** 产品中心库。 */
    public static final String PDC = "pdc";

    /** 存款中心库。 */
    public static final String DPC = "dpc";

    /** 营销中心库。 */
    public static final String CMC = "cmc";

    /** 报送中心库。 */
    public static final String RRC = "rrc";
}
