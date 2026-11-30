package com.homestay.admin.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel("房东认证审核请求")
public class LandlordAuditRequest {
    @ApiModelProperty(value = "审核状态: 2=通过, 3=驳回", required = true, example = "2")
    private Integer certStatus;

    @ApiModelProperty(value = "驳回原因（驳回时必填）", example = "身份证信息不清晰")
    private String auditMsg;

    public Integer getCertStatus() { return certStatus; }
    public void setCertStatus(Integer certStatus) { this.certStatus = certStatus; }
    public String getAuditMsg() { return auditMsg; }
    public void setAuditMsg(String auditMsg) { this.auditMsg = auditMsg; }
}
