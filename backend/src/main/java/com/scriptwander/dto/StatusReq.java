package com.scriptwander.dto;

/**
 * 通用状态变更入参（上架 / 下架、封禁 / 解禁等）
 */
public record StatusReq(Integer status) {
}
