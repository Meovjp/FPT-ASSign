package com.devteria.profile.configuration;

import org.camunda.bpm.engine.IdentityService;
import org.camunda.bpm.engine.identity.Group;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tạo Camunda groups tương ứng với Spring Security roles
 */
@Configuration
public class CamundaIdentityConfiguration {

    @Bean
    public CommandLineRunner initCamundaGroups(IdentityService identityService) {
        return args -> {
            // Tạo group ROLE_ADMIN nếu chưa tồn tại
            if (identityService.createGroupQuery().groupId("ROLE_ADMIN").count() == 0) {
                Group adminGroup = identityService.newGroup("ROLE_ADMIN");
                adminGroup.setName("Administrators");
                adminGroup.setType("SYSTEM");
                identityService.saveGroup(adminGroup);
            }

            // Tạo group ROLE_BORROWER nếu chưa tồn tại
            if (identityService.createGroupQuery().groupId("ROLE_BORROWER").count() == 0) {
                Group borrowerGroup = identityService.newGroup("ROLE_BORROWER");
                borrowerGroup.setName("Borrowers");
                borrowerGroup.setType("SYSTEM");
                identityService.saveGroup(borrowerGroup);
            }
        };
    }

}