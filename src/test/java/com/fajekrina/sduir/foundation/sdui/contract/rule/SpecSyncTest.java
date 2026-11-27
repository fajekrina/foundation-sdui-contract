package com.fajekrina.sduir.foundation.sdui.contract.rule;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/// The copy of the package's spec in this repo is the package's spec (`./gradlew syncSpec` after a
/// spec change). Compared only when the package is checked out next to this repo (the sdui-r
/// workspace); a build of this repo alone skips it, and says so, and every other test reads the copy.
class SpecSyncTest {
    private static final Path PACKAGE = Path.of("../../package/spec");
    private static final Path JAR = Path.of("src/main/resources/sdui-r/spec");
    private static final Path TESTS = Path.of("src/test/resources/sdui-r/spec");

    @Test
    void theCopyIsThePackagesSpec() throws Exception {
        Assumptions.assumeTrue(Files.isDirectory(PACKAGE), "package/spec is not checked out next to this repo: the copy is not compared");
        List<String> wrong = new ArrayList<>();
        for (String f : new String[]{"sdui.schema.json", "bounds.json", "content.json"}) compare(PACKAGE.resolve(f), JAR.resolve(f), f, wrong);
        TreeSet<String> inPackage = files(PACKAGE, "fixtures");
        inPackage.add("operations.json");
        TreeSet<String> inCopy = files(TESTS, "fixtures");
        if (Files.exists(TESTS.resolve("operations.json"))) inCopy.add("operations.json");
        for (String f : inPackage) {
            if (!inCopy.contains(f)) wrong.add(f + ": not copied");
            else compare(PACKAGE.resolve(f), TESTS.resolve(f), f, wrong);
        }
        for (String f : inCopy) if (!inPackage.contains(f)) wrong.add(f + ": no longer in the package");
        assertThat(wrong).as("run ./gradlew syncSpec").isEmpty();
    }

    private static void compare(Path source, Path copy, String name, List<String> wrong) throws Exception {
        if (!Files.exists(copy)) { wrong.add(name + ": not copied"); return; }
        if (!Files.readString(source).replace("\r\n", "\n").equals(Files.readString(copy).replace("\r\n", "\n"))) wrong.add(name + ": differs");
    }

    private static TreeSet<String> files(Path root, String dir) throws Exception {
        TreeSet<String> out = new TreeSet<>();
        if (!Files.isDirectory(root.resolve(dir))) return out;
        try (Stream<Path> s = Files.walk(root.resolve(dir))) {
            s.filter(Files::isRegularFile).forEach((p) -> out.add(root.relativize(p).toString().replace('\\', '/')));
        }
        return out;
    }
}
