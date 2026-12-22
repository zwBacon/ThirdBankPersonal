package com.target.ufs.iam.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 配置中心出参对象集合。
 */
public final class CfgVO {

    private CfgVO() {
    }

    /** 登录结果（token + 身份 + 权限 + 菜单） */
    @Data
    public static class LoginVO {
        private String token;
        private UserInfoVO userInfo;
        private List<String> permissions = new ArrayList<>();
        private List<String> roles = new ArrayList<>();
        private List<ModuleVO> modules = new ArrayList<>();
        private List<MenuVO> menus = new ArrayList<>();
    }

    /** 当前登录用户信息 */
    @Data
    public static class UserInfoVO {
        private Long userId;
        private String username;
        private String realName;
        private String appCode;
        private Long orgId;
        private Long deptId;
        private String orgName;
        private String deptName;
        private Boolean superAdmin;
    }

    /** 一级业务中心导航 */
    @Data
    public static class ModuleVO {
        private String appCode;
        private String appName;
        private String icon;
        private String homeRoute;
        private Integer sortNo;
    }

    /** 菜单树节点 */
    @Data
    public static class MenuVO {
        private Long id;
        private String menuCode;
        private String menuName;
        private String menuType;
        private String appCode;
        private String parentCode;
        private String routeName;
        private String routePath;
        private String component;
        private String icon;
        private String permissionCode;
        private Integer sortNo;
        private Integer visible;
        private List<MenuVO> children = new ArrayList<>();
    }

    /** 用户列表项（不含密码） */
    @Data
    public static class UserVO {
        private Long id;
        private String userCode;
        private String username;
        private String realName;
        private String appCode;
        private String status;
        private Boolean superAdmin;
        private Long mainOrgId;
        private Long mainDeptId;
        private Long mainPositionId;
        private String orgName;
        private String deptName;
        private String positionName;
        private Integer approvalEnabled;
        private String userType;
        private String employeeNo;
        private String mobile;
        private String email;
        private String effectiveStart;
        private String effectiveEnd;
        private Integer mfaFlag;
        private String exceptionScope;
        private LocalDateTime lastLoginTime;
        private List<Long> roleIds = new ArrayList<>();
        private List<String> roleNames = new ArrayList<>();
        private List<Long> positionIds = new ArrayList<>();
        private List<Long> deptIds = new ArrayList<>();
    }

    @Data
    public static class ApproverUserVO {
        private Long id;
        private String username;
        private String realName;
        private String employeeNo;
        private Long positionId;
    }

    @Data
    public static class ApproverPositionVO {
        private Long id;
        private String positionCode;
        private String positionName;
        private List<ApproverUserVO> users = new ArrayList<>();
    }

    @Data
    public static class ApproverDeptVO {
        private Long id;
        private String deptCode;
        private String deptName;
        private List<ApproverPositionVO> positions = new ArrayList<>();
    }

    @Data
    public static class ApproverOrgVO {
        private Long id;
        private String orgCode;
        private String orgName;
        private String orgType;
        private List<ApproverDeptVO> depts = new ArrayList<>();
    }

    @Data
    public static class ApproverValidateVO {
        private Boolean qualified;
        private List<String> messages = new ArrayList<>();
    }
}
