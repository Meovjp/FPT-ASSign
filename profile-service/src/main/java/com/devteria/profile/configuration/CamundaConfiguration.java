package com.devteria.profile.configuration;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CamundaConfiguration {

//
//    @Bean
//    @Primary
//    @ConfigurationProperties("spring.datasource")
//    public DataSourceProperties mainDataSourceProperties() {
//        return new DataSourceProperties();
//    }
//
//    @Bean
//    @Primary
//    @ConfigurationProperties("spring.datasource.hikari")
//    public DataSource mainDataSource() {
//        return mainDataSourceProperties()
//                .initializeDataSourceBuilder()
//                .type(HikariDataSource.class)
//                .build();
//    }
//
//    @Bean
//    @Primary
//    public PlatformTransactionManager transactionManager(
//            @Qualifier("mainDataSource") DataSource mainDataSource) {
//        return new DataSourceTransactionManager(mainDataSource);
//    }
//
//    @Bean
//    @ConfigurationProperties("camunda.datasource")
//    public DataSourceProperties camundaDataSourceProperties() {
//        return new DataSourceProperties();
//    }
//
//    @Bean(name = "camundaBpmDataSource")
//    @ConfigurationProperties("camunda.datasource.hikari")
//    public DataSource camundaBpmDataSource() {
//        return camundaDataSourceProperties()
//                .initializeDataSourceBuilder()
//                .type(HikariDataSource.class)
//                .build();
//    }
//
//    @Bean(name = "camundaBpmTransactionManager")
//    public PlatformTransactionManager camundaBpmTransactionManager(
//            @Qualifier("camundaBpmDataSource") DataSource camundaBpmDataSource) {
//        return new DataSourceTransactionManager(camundaBpmDataSource);
//    }
}