package com.devteria.profile.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAccountPageResponse {
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private List<AdminAccountListItemResponse> items;
}
