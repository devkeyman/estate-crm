package dev.moonjong.crmledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CrmLedgerApplication {

    public static void main(String[] args) {
        SpringApplication.run(CrmLedgerApplication.class, args);
    }
}
