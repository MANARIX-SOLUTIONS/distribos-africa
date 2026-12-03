package com.distribos;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
    packages = "com.distribos",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleArchitectureTest {

  @ArchTest
  static final ArchRule modulesAreFreeOfCycles =
      SlicesRuleDefinition.slices()
          .matching("com.distribos.(*)..")
          .should()
          .beFreeOfCycles();

  @ArchTest
  static final ArchRule domainDoesNotDependOnSpring =
      noClasses()
          .that().resideInAPackage("com.distribos..domain..")
          .should().dependOnClassesThat()
          .resideInAPackage("org.springframework..");

  @ArchTest
  static final ArchRule apiDoesNotDependOnInfrastructure =
      noClasses()
          .that().resideInAPackage("com.distribos..api..")
          .should().dependOnClassesThat()
          .resideInAPackage("com.distribos..infrastructure..");
}
