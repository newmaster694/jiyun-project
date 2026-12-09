package com.jiyun.admin.domain.dto;

import java.util.Map;

public record AuthDTO(String principal, String certificate, Map<String, Object> extra) {
}
