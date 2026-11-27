package com.fajekrina.sduir.foundation.sdui.contract.config;

import com.fajekrina.sduir.foundation.sdui.contract.rule.SpecContract;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/// The contract's beans for a Spring service: {@link SpecContract} (the spec of this library,
/// loaded once), replaceable by a bean of the service. The other rules are static.
@AutoConfiguration
public class SduiContractConfig {

    @Bean
    @ConditionalOnMissingBean
    public SpecContract specContract() { return new SpecContract(); }
}
