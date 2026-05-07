package com.devteria.profile.dto.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileReportDTO {
    private String profileId;
    private String userId;
    private String firstName;
    private String lastName;
}
