package com.devteria.profile.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAccountSearchRequest {
    private int page = 0;
    private int size = 10;
    private String sort = "username,asc";
    private String keyword;
}
