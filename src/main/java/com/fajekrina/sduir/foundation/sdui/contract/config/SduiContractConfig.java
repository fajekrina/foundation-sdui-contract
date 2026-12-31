package com.fajekrina.sduir.foundation.sdui.contract.config;

import com.fajekrina.sduir.foundation.sdui.contract.rule.SpecContract;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
public class SduiContractConfig {

    @Bean
    @ConditionalOnMissingBean
    public SpecContract specContract() { return new SpecContract(); }
}
