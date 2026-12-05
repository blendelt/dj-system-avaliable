package com.crate.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Garante, a cada build, que as camadas não se misturam. */
@AnalyzeClasses(packages = "com.crate", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    @ArchTest
    static final ArchRule domainIsPureJava = noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..application..", "..adapter..", "..config..", "org.springframework..", "com.anthropic..", "tools.jackson..");

    @ArchTest
    static final ArchRule applicationKnowsNoFrameworkOrAdapter = noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter..", "..config..", "org.springframework..", "com.anthropic..", "tools.jackson..");

    @ArchTest
    static final ArchRule adaptersDoNotTalkToEachOther = slices().matching("com.crate.adapter.(*).(*)..")
            .should().notDependOnEachOther();

    @ArchTest
    static final ArchRule onlyClaudeAdapterUsesAnthropicSdk = noClasses().that()
            .resideOutsideOfPackages("..adapter.out.claude..", "..config..")
            .should().dependOnClassesThat().resideInAPackage("com.anthropic..");

    @ArchTest
    static final ArchRule onlyPersistenceAdapterTouchesSql = noClasses().that()
            .resideOutsideOfPackages("..adapter.out.persistence..", "..config..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework.jdbc..", "java.sql..");

    @ArchTest
    static final ArchRule securityStaysAtTheEdge = noClasses().that()
            .resideOutsideOfPackages("..adapter.in.web..", "..config..")
            .should().dependOnClassesThat().resideInAPackage("org.springframework.security..");
}
