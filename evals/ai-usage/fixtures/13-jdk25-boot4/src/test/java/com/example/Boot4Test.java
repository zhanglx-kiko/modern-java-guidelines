package com.example;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(Boot4Test.Config.class)
class Boot4Test {
    @Configuration(proxyBeanMethods = false)
    static class Config {}

    @MockBean
    DataSource source;

    @Test
    void registersDataSource(ApplicationContext context) {
        assertThat(context.getBean(DataSource.class)).isSameAs(source);
    }
}
