package io.github.mpsk.orderservice;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class DatabaseSmokeTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldExecuteSelectDualQuery(){
        Integer result = jdbcTemplate.queryForObject(
                "SELECT 1 FROM DUAL", Integer.class
        );

        Assertions.assertEquals(1, result);
    }
}
