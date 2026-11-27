package com.fajekrina.sduir.foundation.sdui.contract.config;

import com.fajekrina.sduir.foundation.sdui.contract.rule.SpecContract;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/// The contract in a Spring service: the autoconfig gives the SpecContract bean (a service's own
/// wins), and Spring stays out of the rules — only `config/` (wiring) and `exception/` (HttpStatus)
/// refer to it, so every rule is a plain function of its input.
class ContractSpringTest {
    private static final Path CLASSES = Path.of("build/classes/java/main/com/fajekrina/sduir/foundation/sdui/contract");

    @Test
    void theAutoconfigGivesTheSpecContractAndAServiceBeanWins() {
        var runner = new ApplicationContextRunner().withConfiguration(AutoConfigurations.of(SduiContractConfig.class));
        runner.run((ctx) -> assertThat(ctx).hasSingleBean(SpecContract.class));
        SpecContract own = new SpecContract();
        runner.withBean(SpecContract.class, () -> own).run((ctx) -> assertThat(ctx.getBean(SpecContract.class)).isSameAs(own));
    }

    @Test
    void springOnlyInConfigAndException() throws Exception {
        List<String> wrong = new ArrayList<>();
        int read = 0;
        try (Stream<Path> files = Files.walk(CLASSES)) {
            for (Path f : files.filter((p) -> p.toString().endsWith(".class")).toList()) {
                String rel = CLASSES.relativize(f).toString().replace('\\', '/');
                read++;
                if (rel.startsWith("config/") || rel.startsWith("exception/")) continue;
                // the constant pool names every class a class file refers to (as a/b/C)
                String bytes = new String(Files.readAllBytes(f), StandardCharsets.ISO_8859_1);
                if (bytes.contains("org/springframework/")) wrong.add(rel);
            }
        }
        assertThat(read).isGreaterThan(15);
        assertThat(wrong).as("rules that refer to Spring").isEmpty();
    }
}
