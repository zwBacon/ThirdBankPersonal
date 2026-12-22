package com.target.ufs.product.service.product;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.dto.request.product.ProductCreateRequest;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Set;

/**
 * 产品创建按类型校验器（v2.6）。
 *
 * <p>字段口径来源：《产品字段.md》新建产品页 Step1~Step5。</p>
 *
 * <p>白名单只决定“是否接收字段”，本校验器决定“接收后是否满足业务规则”。</p>
 */
public final class ProductTypeFieldValidator {

    private ProductTypeFieldValidator() {
    }

    private static final Set<String> SUPPORTED_TYPES = Set.of(
            "FIXED_DEPOSIT", "CURRENT_DEPOSIT", "LARGE_CERTIFICATE",
            "STRUCTURED_DEPOSIT", "CALL_DEPOSIT", "AGREEMENT_DEPOSIT");

    private static final Set<String> NEED_MATURITY_TYPES = Set.of(
            "FIXED_DEPOSIT", "LARGE_CERTIFICATE", "STRUCTURED_DEPOSIT", "AGREEMENT_DEPOSIT");

    private static final BigDecimal CD_INDIVIDUAL_MIN = new BigDecimal("200000");
    private static final BigDecimal CD_INSTITUTION_MIN = new BigDecimal("10000000");

    /**
     * 完整校验：通用必填 + 区间联动 + 按类型必填。
     */
    public static void validate(ProductCreateRequest req) {
        validateCommon(req);
        validateDateAndAmount(req);
        validateRate(req);
        validateWithdraw(req);
        validateByProductType(req);
    }

    // ==================== 通用 ====================

    private static void validateCommon(ProductCreateRequest req) {
        requireNonEmpty(req.getProductCode(), "产品代码");
        if (!req.getProductCode().matches("[A-Za-z0-9_\\-]{1,50}")) {
            throw fail("产品代码仅支持字母、数字、下划线和中划线，长度不超过 50");
        }
        requireNonEmpty(req.getProductName(), "产品名称");
        String type = req.getProductType();
        requireNonEmpty(type, "产品类型");
        if (!SUPPORTED_TYPES.contains(type)) {
            throw fail("不支持的产品类型：" + type);
        }
        requireNonEmpty(req.getRiskLevel(), "产品风险等级");

        // 币种：优先 currencyCode，兼容旧 suitCurrency
        String currency = StringUtils.hasText(req.getCurrencyCode())
                ? req.getCurrencyCode() : req.getSuitCurrency();
        requireNonEmpty(currency, "币种");
        if (!ProductConstants.SUPPORTED_CURRENCIES.contains(currency.toUpperCase())) {
            throw fail("不支持的币种：" + currency + "（仅支持国际通用货币）");
        }
    }

    // ==================== 日期 / 金额 ====================

    private static void validateDateAndAmount(ProductCreateRequest req) {
        requireNonEmpty(req.getRaiseStartDate(), "募集起始日");
        requireNonEmpty(req.getRaiseEndDate(), "募集结束日");
        requireNonEmpty(req.getValueDate(), "起息日");

        // 前端 DatePicker（input[type=date]）输出 yyyy-MM-dd；
        // 历史数据/接口约定为 yyyyMMdd，此处统一归一化后再比较与落库。
        String raiseStart = normalizeDate(req.getRaiseStartDate(), "募集起始日");
        String raiseEnd = normalizeDate(req.getRaiseEndDate(), "募集结束日");
        String valueDate = normalizeDate(req.getValueDate(), "起息日");
        String maturityDate = normalizeDate(req.getMaturityDate(), "到期日");

        if (raiseStart.compareTo(raiseEnd) > 0) {
            throw fail("募集起始日不能晚于募集结束日");
        }
        if (raiseEnd.compareTo(valueDate) > 0) {
            throw fail("起息日不能早于募集结束日");
        }
        if (maturityDate != null) {
            if (maturityDate.compareTo(valueDate) <= 0) {
                throw fail("到期日必须晚于起息日");
            }
        } else if (NEED_MATURITY_TYPES.contains(req.getProductType())) {
            throw fail("当前产品类型到期日不能为空");
        }
        // 归一化后回写，保证主表落库格式统一为 yyyyMMdd
        req.setRaiseStartDate(raiseStart);
        req.setRaiseEndDate(raiseEnd);
        req.setValueDate(valueDate);
        req.setMaturityDate(maturityDate);

        if (StringUtils.hasText(req.getTermValue()) && !StringUtils.hasText(req.getTermUnit())) {
            throw fail("填写产品期限时必须选择期限单位");
        }

        BigDecimal minAmount = decimal(req.getMinAmount(), "起购金额");
        requirePositive(minAmount, "起购金额");
        BigDecimal maxAmount = decimal(req.getMaxAmount(), "产品总额度");
        requirePositive(maxAmount, "产品总额度");
        if (maxAmount.compareTo(minAmount) < 0) {
            throw fail("产品总额度不能小于起购金额");
        }
        BigDecimal increment = decimal(req.getIncrementAmount(), "递增金额");
        if (increment != null) {
            if (increment.signum() < 0) {
                throw fail("递增金额不能为负数");
            }
            if (increment.compareTo(minAmount) > 0) {
                throw fail("递增金额不能大于起购金额");
            }
        }
        BigDecimal individualLimit = decimal(req.getIndividualSingleLimit(), "个人客户单笔上限");
        if (individualLimit != null && individualLimit.compareTo(minAmount) < 0) {
            throw fail("个人客户单笔上限不能小于起购金额");
        }
        BigDecimal institutionLimit = decimal(req.getInstitutionSingleLimit(), "机构客户单笔上限");
        if (institutionLimit != null && institutionLimit.compareTo(minAmount) < 0) {
            throw fail("机构客户单笔上限不能小于起购金额");
        }
    }

    // ==================== 利率 ====================

    private static void validateRate(ProductCreateRequest req) {
        requireNonEmpty(req.getRateType(), "利率类型");
        if ("FIXED".equals(req.getRateType())) {
            BigDecimal annualRate = decimal(req.getAnnualRate(), "年化利率");
            if (annualRate == null) {
                throw fail("固定利率产品年化利率不能为空");
            }
            checkPercent(annualRate, "年化利率");
        } else if ("FLOAT".equals(req.getRateType())) {
            BigDecimal benchmarkRate = decimal(req.getBenchmarkRate(), "基准利率");
            if (benchmarkRate == null) {
                throw fail("浮动利率产品基准利率不能为空");
            }
            checkPercent(benchmarkRate, "基准利率");
            requireNonEmpty(req.getFloatMethod(), "浮动方式");
            BigDecimal floatValue = decimal(req.getFloatValue(), "浮动值");
            if (floatValue == null || floatValue.signum() < 0) {
                throw fail("浮动值不能为空且不能为负数");
            }
        }
        BigDecimal agreedEarlyRate = decimal(req.getAgreedEarlyRate(), "约定提前支取利率");
        if (agreedEarlyRate != null) {
            checkPercent(agreedEarlyRate, "约定提前支取利率");
        }
        BigDecimal rateFloatRatio = decimal(req.getRateFloatRatio(), "利率上浮比例");
        if (rateFloatRatio != null) {
            checkPercent(rateFloatRatio, "利率上浮比例");
        }
    }

    // ==================== 支取 / 续存 ====================

    private static void validateWithdraw(ProductCreateRequest req) {
        if ("TRUE".equals(req.getEarlyWithdraw())) {
            requireNonEmpty(req.getEarlyWithdrawInterestMethod(), "提前支取计息方式");
            if ("AGREED".equals(req.getEarlyWithdrawInterestMethod())) {
                requireNonEmpty(req.getAgreedEarlyRate(), "约定提前支取利率");
            }
        }
        if ("TRUE".equals(req.getAutoRenew())) {
            BigDecimal times = decimal(req.getAutoRenewTimes(), "自动续存次数");
            if (times == null || times.signum() <= 0) {
                throw fail("开启自动续存时，自动续存次数必须大于 0");
            }
        }
    }

    // ==================== 按类型必填 ====================

    private static void validateByProductType(ProductCreateRequest req) {
        String type = req.getProductType();
        switch (type) {
            case "LARGE_CERTIFICATE" -> {
                requireNonEmpty(req.getIssueTarget(), "发行对象");
                requireNonEmpty(req.getCertificateForm(), "存单凭证形式");
                if (req.getIssueTarget().contains("INDIVIDUAL")) {
                    BigDecimal v = decimal(req.getIndividualStartAmount(), "个人认购起点金额");
                    if (v == null || v.compareTo(CD_INDIVIDUAL_MIN) < 0) {
                        throw fail("大额存单个人认购起点金额不得低于 200000 元");
                    }
                }
                if (req.getIssueTarget().contains("INSTITUTION")) {
                    BigDecimal v = decimal(req.getInstitutionStartAmount(), "机构认购起点金额");
                    if (v == null || v.compareTo(CD_INSTITUTION_MIN) < 0) {
                        throw fail("大额存单机构认购起点金额不得低于 10000000 元");
                    }
                }
                if ("TRUE".equals(req.getCanTransfer())) {
                    requireNonEmpty(req.getTransferPlatform(), "转让平台");
                }
            }
            case "STRUCTURED_DEPOSIT" -> {
                requireNonEmpty(req.getLinkedTargetType(), "挂钩标的类型");
                requireNonEmpty(req.getReturnType(), "收益类型");
                BigDecimal min = decimal(req.getMinExpectedRate(), "预期最低年化收益率");
                BigDecimal max = decimal(req.getMaxExpectedRate(), "预期最高年化收益率");
                if (min == null || max == null) {
                    throw fail("结构性存款预期最低/最高年化收益率均不能为空");
                }
                checkPercent(min, "预期最低年化收益率");
                checkPercent(max, "预期最高年化收益率");
                if (min.compareTo(max) > 0) {
                    throw fail("预期最低年化收益率不能高于预期最高年化收益率");
                }
                if ("TRUE".equals(req.getHasKnockOut())) {
                    requireNonEmpty(req.getKnockOutPrice(), "敲出价格/阈值");
                }
            }
            case "FIXED_DEPOSIT" -> requireNonEmpty(req.getCertificateForm(), "存单凭证形式");
            case "CURRENT_DEPOSIT" -> {
                BigDecimal overdraft = decimal(req.getOverdraftLimit(), "透支额度");
                if (overdraft != null && overdraft.signum() < 0) {
                    throw fail("透支额度不能为负数");
                }
            }
            case "CALL_DEPOSIT" -> {
                requireNonEmpty(req.getNoticePeriod(), "通知期限");
                BigDecimal minWithdraw = decimal(req.getMinWithdrawAmount(), "最低支取金额");
                if (minWithdraw != null) {
                    BigDecimal minAmount = decimal(req.getMinAmount(), "起购金额");
                    if (minAmount != null && minWithdraw.compareTo(minAmount) > 0) {
                        throw fail("最低支取金额不能大于起购金额");
                    }
                }
            }
            case "AGREEMENT_DEPOSIT" -> {
                requireNonEmpty(req.getAgreementNo(), "协议编号");
                requireNonEmpty(req.getAgreementType(), "协议类型");
            }
            default -> throw fail("不支持的产品类型：" + type);
        }
    }

    // ==================== 草稿（按已填模块门控校验） ====================

    /**
     * 草稿校验：按「已填模块」门控，只校验已填写模块的内部必填与跨字段逻辑。
     *
     * <p>规则：</p>
     * <ol>
     *   <li>基础与分类信息是草稿必填模块：产品名称、产品类型（产品编码由后端生成或沿用库内编码）</li>
     *   <li>发行与期限、金额与额度、利率与计息、支取与续存：模块内<b>任意字段有值</b>才触发该模块校验</li>
     *   <li>模块内部：校验模块必填项 + 字段间联动（日期先后、金额大小、利率区间等）</li>
     *   <li>未填写模块完全跳过，不要求补全；正式提交仍走 {@link #validate(ProductCreateRequest)} 全量校验</li>
     * </ol>
     */
    public static void validateDraft(ProductCreateRequest req) {
        if (req == null) {
            throw fail("请求不能为空");
        }

        // ① 基础与分类信息（必填模块）
        requireNonEmpty(req.getProductName(), "产品名称");
        String type = req.getProductType();
        requireNonEmpty(type, "产品类型");
        if (!SUPPORTED_TYPES.contains(type)) {
            throw fail("不支持的产品类型：" + type);
        }
        checkMaxLength(req.getProductName(), 100, "产品名称");
        checkMaxLength(req.getProductShortName(), 50, "产品简称");
        checkMaxLength(req.getProductNameEn(), 100, "产品英文名称");
        if (StringUtils.hasText(req.getProductCode())
                && !req.getProductCode().matches("[A-Za-z0-9_\\-]{1,50}")) {
            throw fail("产品代码仅支持字母、数字、下划线和中划线，长度不超过 50");
        }
        String currency = StringUtils.hasText(req.getCurrencyCode())
                ? req.getCurrencyCode() : req.getSuitCurrency();
        if (StringUtils.hasText(currency)
                && !ProductConstants.SUPPORTED_CURRENCIES.contains(currency.toUpperCase())) {
            throw fail("不支持的币种：" + currency + "（仅支持国际通用货币）");
        }

        // ② 发行与期限信息：仅在该模块有值时校验
        if (anyText(req.getRaiseStartDate(), req.getRaiseEndDate(), req.getValueDate(),
                req.getMaturityDate(), req.getTermValue(), req.getTermUnit(),
                req.getIsOpenEnded(), req.getOpenFrequency())) {
            validateDraftDates(req);
        }

        // ③ 金额与额度信息：仅在该模块有值时校验
        if (anyText(req.getMinAmount(), req.getMaxAmount(), req.getIncrementAmount(),
                req.getIndividualSingleLimit(), req.getInstitutionSingleLimit(),
                req.getDailyLimit(), req.getSingleCustomerLimit())) {
            validateDraftAmounts(req);
        }

        // ④ 利率与计息信息：仅在该模块有值时校验
        if (anyText(req.getRateType(), req.getAnnualRate(), req.getBenchmarkRate(),
                req.getFloatMethod(), req.getFloatValue(), req.getInterestMethod(),
                req.getPaymentMethod(), req.getDayCountBasis(), req.getRateFloatRatio())) {
            validateDraftRate(req);
        }

        // ⑤ 支取与续存：仅在该子模块有值时校验
        if (anyText(req.getEarlyWithdraw(), req.getEarlyWithdrawInterestMethod(),
                req.getAgreedEarlyRate(), req.getCanPledge(), req.getCanTransfer(),
                req.getAutoRenew(), req.getAutoRenewTimes())) {
            validateDraftWithdraw(req);
        }

        // ⑥ 类型专属：仅在该类型的专属字段有值时校验
        validateDraftTypeSpecific(req);
    }

    private static void validateDraftDates(ProductCreateRequest req) {
        requireNonEmpty(req.getRaiseStartDate(), "募集起始日");
        requireNonEmpty(req.getRaiseEndDate(), "募集结束日");
        requireNonEmpty(req.getValueDate(), "起息日");

        String raiseStart = normalizeDate(req.getRaiseStartDate(), "募集起始日");
        String raiseEnd = normalizeDate(req.getRaiseEndDate(), "募集结束日");
        String valueDate = normalizeDate(req.getValueDate(), "起息日");
        String maturityDate = normalizeDate(req.getMaturityDate(), "到期日");

        if (raiseStart.compareTo(raiseEnd) > 0) {
            throw fail("募集起始日不能晚于募集结束日");
        }
        if (raiseEnd.compareTo(valueDate) > 0) {
            throw fail("起息日不能早于募集结束日");
        }
        if (maturityDate != null && maturityDate.compareTo(valueDate) <= 0) {
            throw fail("到期日必须晚于起息日");
        }
        if (StringUtils.hasText(req.getTermValue()) && !StringUtils.hasText(req.getTermUnit())) {
            throw fail("填写产品期限时必须选择期限单位");
        }
        // 归一化后回写，保证草稿落库格式统一为 yyyyMMdd
        req.setRaiseStartDate(raiseStart);
        req.setRaiseEndDate(raiseEnd);
        req.setValueDate(valueDate);
        req.setMaturityDate(maturityDate);
    }

    private static void validateDraftAmounts(ProductCreateRequest req) {
        BigDecimal minAmount = decimal(req.getMinAmount(), "起购金额");
        BigDecimal maxAmount = decimal(req.getMaxAmount(), "产品总额度");
        BigDecimal increment = decimal(req.getIncrementAmount(), "递增金额");
        BigDecimal individualLimit = decimal(req.getIndividualSingleLimit(), "个人客户单笔上限");
        BigDecimal institutionLimit = decimal(req.getInstitutionSingleLimit(), "机构客户单笔上限");
        decimal(req.getDailyLimit(), "单日累计限额");
        decimal(req.getSingleCustomerLimit(), "单客户累计上限");

        requirePositive(minAmount, "起购金额");
        requirePositive(maxAmount, "产品总额度");
        if (maxAmount.compareTo(minAmount) < 0) {
            throw fail("产品总额度不能小于起购金额");
        }
        if (increment != null) {
            if (increment.signum() < 0) {
                throw fail("递增金额不能为负数");
            }
            if (increment.compareTo(minAmount) > 0) {
                throw fail("递增金额不能大于起购金额");
            }
        }
        if (individualLimit != null && individualLimit.compareTo(minAmount) < 0) {
            throw fail("个人客户单笔上限不能小于起购金额");
        }
        if (institutionLimit != null && institutionLimit.compareTo(minAmount) < 0) {
            throw fail("机构客户单笔上限不能小于起购金额");
        }
    }

    private static void validateDraftRate(ProductCreateRequest req) {
        String rateType = req.getRateType();
        requireNonEmpty(rateType, "利率类型");
        if (!"FIXED".equals(rateType) && !"FLOAT".equals(rateType)) {
            throw fail("不支持的利率类型：" + rateType);
        }
        if ("FIXED".equals(rateType)) {
            BigDecimal annualRate = decimal(req.getAnnualRate(), "年化利率");
            if (annualRate == null) {
                throw fail("固定利率产品年化利率不能为空");
            }
            checkPercent(annualRate, "年化利率");
        } else {
            BigDecimal benchmarkRate = decimal(req.getBenchmarkRate(), "基准利率");
            if (benchmarkRate == null) {
                throw fail("浮动利率产品基准利率不能为空");
            }
            checkPercent(benchmarkRate, "基准利率");
            requireNonEmpty(req.getFloatMethod(), "浮动方式");
            BigDecimal floatValue = integer(req.getFloatValue(), "浮动值");
            if (floatValue == null || floatValue.signum() < 0) {
                throw fail("浮动值不能为空且不能为负数");
            }
        }
        BigDecimal agreedEarlyRate = decimal(req.getAgreedEarlyRate(), "约定提前支取利率");
        if (agreedEarlyRate != null) {
            checkPercent(agreedEarlyRate, "约定提前支取利率");
        }
        BigDecimal rateFloatRatio = decimal(req.getRateFloatRatio(), "利率上浮比例");
        if (rateFloatRatio != null) {
            checkPercent(rateFloatRatio, "利率上浮比例");
        }
    }

    private static void validateDraftWithdraw(ProductCreateRequest req) {
        if ("TRUE".equals(req.getEarlyWithdraw())) {
            requireNonEmpty(req.getEarlyWithdrawInterestMethod(), "提前支取计息方式");
        }
        if ("AGREED".equals(req.getEarlyWithdrawInterestMethod())) {
            requireNonEmpty(req.getAgreedEarlyRate(), "约定提前支取利率");
        }
        if ("TRUE".equals(req.getAutoRenew())) {
            BigDecimal times = integer(req.getAutoRenewTimes(), "自动续存次数");
            if (times == null || times.signum() <= 0) {
                throw fail("开启自动续存时，自动续存次数必须大于 0");
            }
        } else {
            BigDecimal autoRenewTimes = integer(req.getAutoRenewTimes(), "自动续存次数");
            if (autoRenewTimes != null && autoRenewTimes.signum() < 0) {
                throw fail("自动续存次数不能为负数");
            }
        }
        BigDecimal overdraft = decimal(req.getOverdraftLimit(), "透支额度");
        if (overdraft != null && overdraft.signum() < 0) {
            throw fail("透支额度不能为负数");
        }
        BigDecimal minWithdraw = decimal(req.getMinWithdrawAmount(), "最低支取金额");
        if (minWithdraw != null && minWithdraw.signum() < 0) {
            throw fail("最低支取金额不能为负数");
        }
        BigDecimal minRetain = decimal(req.getMinRetainAmount(), "最低留存金额");
        if (minRetain != null && minRetain.signum() < 0) {
            throw fail("最低留存金额不能为负数");
        }
    }

    /**
     * 类型专属校验：仅当「当前类型对应的专属字段组」有值时触发，
     * 避免只填了支取/续存就把整组类型专属字段全部判为必填。
     */
    private static void validateDraftTypeSpecific(ProductCreateRequest req) {
        String type = req.getProductType();
        if (!StringUtils.hasText(type)) {
            return;
        }
        if (!typeSpecificTouched(type, req)) {
            return;
        }
        switch (type) {
            case "LARGE_CERTIFICATE" -> {
                requireNonEmpty(req.getIssueTarget(), "发行对象");
                requireNonEmpty(req.getCertificateForm(), "存单凭证形式");
                if (req.getIssueTarget().contains("INDIVIDUAL")) {
                    BigDecimal v = decimal(req.getIndividualStartAmount(), "个人认购起点金额");
                    if (v == null || v.compareTo(CD_INDIVIDUAL_MIN) < 0) {
                        throw fail("大额存单个人认购起点金额不得低于 200000 元");
                    }
                }
                if (req.getIssueTarget().contains("INSTITUTION")) {
                    BigDecimal v = decimal(req.getInstitutionStartAmount(), "机构认购起点金额");
                    if (v == null || v.compareTo(CD_INSTITUTION_MIN) < 0) {
                        throw fail("大额存单机构认购起点金额不得低于 10000000 元");
                    }
                }
                if ("TRUE".equals(req.getCanTransfer())) {
                    requireNonEmpty(req.getTransferPlatform(), "转让平台");
                }
            }
            case "STRUCTURED_DEPOSIT" -> {
                requireNonEmpty(req.getLinkedTargetType(), "挂钩标的类型");
                requireNonEmpty(req.getReturnType(), "收益类型");
                BigDecimal min = decimal(req.getMinExpectedRate(), "预期最低年化收益率");
                BigDecimal max = decimal(req.getMaxExpectedRate(), "预期最高年化收益率");
                if (min == null || max == null) {
                    throw fail("结构性存款预期最低/最高年化收益率均不能为空");
                }
                checkPercent(min, "预期最低年化收益率");
                checkPercent(max, "预期最高年化收益率");
                if (min.compareTo(max) > 0) {
                    throw fail("预期最低年化收益率不能高于预期最高年化收益率");
                }
                if ("TRUE".equals(req.getHasKnockOut())) {
                    requireNonEmpty(req.getKnockOutPrice(), "敲出价格/阈值");
                }
            }
            case "FIXED_DEPOSIT" -> requireNonEmpty(req.getCertificateForm(), "存单凭证形式");
            case "CURRENT_DEPOSIT" -> {
                BigDecimal overdraft = decimal(req.getOverdraftLimit(), "透支额度");
                if (overdraft != null && overdraft.signum() < 0) {
                    throw fail("透支额度不能为负数");
                }
            }
            case "CALL_DEPOSIT" -> {
                requireNonEmpty(req.getNoticePeriod(), "通知期限");
                BigDecimal minWithdraw = decimal(req.getMinWithdrawAmount(), "最低支取金额");
                if (minWithdraw != null) {
                    BigDecimal minAmount = decimal(req.getMinAmount(), "起购金额");
                    if (minAmount != null && minWithdraw.compareTo(minAmount) > 0) {
                        throw fail("最低支取金额不能大于起购金额");
                    }
                }
            }
            case "AGREEMENT_DEPOSIT" -> {
                requireNonEmpty(req.getAgreementNo(), "协议编号");
                requireNonEmpty(req.getAgreementType(), "协议类型");
            }
            default -> {
                // SUPPORTED_TYPES 已在入口拦截，此处不可达
            }
        }
    }

    /** 当前产品类型的专属字段组是否已有任意值 */
    private static boolean typeSpecificTouched(String type, ProductCreateRequest req) {
        return switch (type) {
            case "LARGE_CERTIFICATE" -> anyText(req.getIssueTarget(), req.getCertificateForm(),
                    req.getIndividualStartAmount(), req.getInstitutionStartAmount(),
                    req.getTransferPlatform());
            case "STRUCTURED_DEPOSIT" -> anyText(req.getLinkedTargetType(), req.getTargetDetail(),
                    req.getReturnType(), req.getMinExpectedRate(), req.getMaxExpectedRate(),
                    req.getHasKnockOut(), req.getKnockOutPrice());
            case "FIXED_DEPOSIT" -> StringUtils.hasText(req.getCertificateForm());
            case "CURRENT_DEPOSIT" -> anyText(req.getAccountType(), req.getAllowOverdraft(),
                    req.getOverdraftLimit(), req.getMinRetainAmount());
            case "CALL_DEPOSIT" -> anyText(req.getNoticePeriod(), req.getMinWithdrawAmount(),
                    req.getNoticeChannels(), req.getAutoTransferNotice(),
                    req.getTieredInterest(), req.getInterestCycle());
            case "AGREEMENT_DEPOSIT" -> anyText(req.getAgreementNo(), req.getAgreementType(),
                    req.getAgreementSignDate(), req.getCounterpartyName(),
                    req.getSettlementMethod(), req.getEarlyWithdrawClause());
            default -> false;
        };
    }

    private static boolean anyText(String... values) {
        for (String v : values) {
            if (StringUtils.hasText(v)) {
                return true;
            }
        }
        return false;
    }

    // ==================== 工具 ====================

    /**
     * 日期归一化：兼容 {@code yyyy-MM-dd}（前端 DatePicker）与 {@code yyyyMMdd}（接口约定）。
     *
     * @return 紧凑格式 yyyyMMdd；空值返回 null
     */
    private static String normalizeDate(String v, String label) {
        if (!StringUtils.hasText(v)) {
            return null;
        }
        String s = v.trim();
        String compact;
        if (s.matches("\\d{8}")) {
            compact = s;
        } else if (s.matches("\\d{4}-\\d{2}-\\d{2}")) {
            compact = s.replace("-", "");
        } else {
            throw fail(label + "格式应为 yyyyMMdd 或 yyyy-MM-dd");
        }
        try {
            LocalDate.parse(compact, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException e) {
            throw fail(label + "不是有效日期");
        }
        return compact;
    }

    private static BigDecimal decimal(String v, String label) {
        if (!StringUtils.hasText(v)) {
            return null;
        }
        try {
            return new BigDecimal(v.trim());
        } catch (NumberFormatException e) {
            throw fail(label + "必须为数字");
        }
    }

    private static void requirePositive(BigDecimal v, String label) {
        if (v == null || v.signum() <= 0) {
            throw fail(label + "必须大于 0");
        }
    }

    private static void checkPercent(BigDecimal v, String label) {
        if (v.signum() < 0 || v.compareTo(new BigDecimal("100")) > 0) {
            throw fail(label + "必须在 0~100 之间");
        }
    }

    private static void requireNonEmpty(String v, String label) {
        if (!StringUtils.hasText(v)) {
            throw fail(label + "不能为空");
        }
    }

    private static void checkMaxLength(String v, int max, String label) {
        if (StringUtils.hasText(v) && v.trim().length() > max) {
            throw fail(label + "长度不能超过 " + max + " 个字符");
        }
    }

    private static BigDecimal integer(String v, String label) {
        BigDecimal d = decimal(v, label);
        if (d != null && d.stripTrailingZeros().scale() > 0) {
            throw fail(label + "必须为整数");
        }
        return d;
    }

    private static BizException fail(String message) {
        return new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL, message);
    }
}
