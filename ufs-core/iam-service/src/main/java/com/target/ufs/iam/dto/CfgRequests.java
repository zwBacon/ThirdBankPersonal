package com.target.ufs.iam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 配置中心入参对象集合。
 */
public final class CfgRequests {

    private CfgRequests() {
    }

    @Data
    public static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
    }

    @Data
    public static class UserSaveRequest {
        @NotBlank(message = "登录名不能为空")
        private String username;
        private String password;
        @NotBlank(message = "姓名不能为空")
        private String realName;
        private String appCode;
        private String status;
        private Long mainOrgId;
        private Long mainDeptId;
        private Long mainPositionId;
        private Integer approvalEnabled;
        private String userType;
        private String employeeNo;
        private String mobile;
        private String email;
        private String effectiveStart;
        private String effectiveEnd;
        private Integer mfaFlag;
        private String exceptionScope;
        private String remark;
        private List<Long> roleIds;
        private List<Long> positionIds;
        private List<Long> deptIds;
    }

    @Data
    public static class UserStatusRequest {
        @NotBlank(message = "状态不能为空")
        private String status;
        private String reason;
    }

    @Data
    public static class PositionRolesRequest {
        private List<Long> roleIds;
    }

    @Data
    public static class PasswordResetRequest {
        @NotBlank(message = "新密码不能为空")
        private String password;
    }

    @Data
    public static class UserRolesRequest {
        private List<Long> roleIds;
    }

    @Data
    public static class OrgSaveRequest {
        @NotBlank(message = "机构编码不能为空")
        private String orgCode;
        @NotBlank(message = "机构名称不能为空")
        private String orgName;
        private String shortName;
        private String appCode;
        private String orgType;
        private Integer orgLevel;
        private Long parentId;
        private Long parentOrgId;
        private Integer approvalEnabled;
        private String leaderName;
        private String contactPhone;
        private String address;
        private String status;
        private Integer sortNo;
        private String remark;
    }

    @Data
    public static class DeptSaveRequest {
        @NotBlank(message = "部门编码不能为空")
        private String deptCode;
        @NotBlank(message = "部门名称不能为空")
        private String deptName;
        private String appCode;
        @NotNull(message = "所属机构不能为空")
        private Long orgId;
        private Long parentId;
        private String deptType;
        private Long leaderUserId;
        private String leaderName;
        private Integer approvalEnabled;
        private String status;
        private Integer sortNo;
        private String remark;
    }

    @Data
    public static class PositionSaveRequest {
        @NotBlank(message = "岗位编码不能为空")
        private String positionCode;
        @NotBlank(message = "岗位名称不能为空")
        private String positionName;
        @NotNull(message = "所属部门不能为空")
        private Long deptId;
        private String positionLevel;
        private Integer approvalEnabled;
        private String status;
        private Integer sortNo;
        private String description;
        private List<Long> roleIds;
    }

    @Data
    public static class RoleSaveRequest {
        @NotBlank(message = "角色编码不能为空")
        private String roleCode;
        @NotBlank(message = "角色名称不能为空")
        private String roleName;
        private String roleCategory;
        private String roleType;
        private String appCode;
        private String dataScope;
        private Integer approvalEnabled;
        private String status;
        private String description;
        private Integer sortNo;
    }

    @Data
    public static class RolePermissionRequest {
        private List<Long> permissionIds;
    }

    @Data
    public static class DictTypeSaveRequest {
        @NotBlank(message = "字典类型编码不能为空")
        private String dictTypeCode;
        @NotBlank(message = "字典类型名称不能为空")
        private String dictTypeName;
        private String appCode;
        private String storageType;
        private String status;
        private String remark;
    }

    @Data
    public static class DictItemSaveRequest {
        @NotBlank(message = "字典项编码不能为空")
        private String itemCode;
        @NotBlank(message = "字典项名称不能为空")
        private String itemLabel;
        private String itemValue;
        private Integer sortNo;
        private String status;
        private String remark;
    }

    @Data
    public static class MenuUpdateRequest {
        private String menuName;
        private Integer sortNo;
        private Integer visible;
        private String status;
        private String icon;
    }

    @Data
    public static class PermissionUpdateRequest {
        private String permissionName;
        private String status;
        private Integer sortNo;
        private String description;
    }

    @Data
    public static class AppUpdateRequest {
        private String appName;
        private String icon;
        private Integer sortNo;
        private Integer visible;
        private String status;
        private String remark;
    }
}
