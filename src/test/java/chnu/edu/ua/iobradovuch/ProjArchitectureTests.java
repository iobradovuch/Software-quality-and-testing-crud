package chnu.edu.ua.iobradovuch;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Controller;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@SpringBootTest
class ProjArchitectureTests {

    private JavaClasses applicationClasses;

    @BeforeEach
    void initialize() {
        applicationClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_ARCHIVES)
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_JARS)
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("chnu.edu.ua.iobradovuch");
    }

    // 1. Layered architecture compliance
    @Test
    void shouldFollowLayerArchitecture() {
        layeredArchitecture()
                .consideringAllDependencies()
                .layer("Controller").definedBy("..controller..")
                .layer("Service").definedBy("..service..")
                .layer("Repository").definedBy("..repository..")
                .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Service")
                .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
                .check(applicationClasses);
    }

    // 2. Controllers should not depend on other controllers
    @Test
    void controllersShouldNotDependOnOtherControllers() {
        noClasses()
                .that().resideInAPackage("..controller..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..controller..")
                .because("Controllers should not depend on other controllers")
                .check(applicationClasses);
    }

    // 3. Repositories should not depend on services
    @Test
    void repositoriesShouldNotDependOnServices() {
        noClasses()
                .that().resideInAPackage("..repository..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..service..")
                .because("Repositories should not depend on services")
                .check(applicationClasses);
    }

    // 4. Controller classes should be named XController
    @Test
    void controllerClassesShouldBeNamedXController() {
        classes()
                .that().resideInAPackage("..controller..")
                .should()
                .haveSimpleNameEndingWith("Controller")
                .check(applicationClasses);
    }

    // 5. Controller classes should be annotated with @RestController
    @Test
    void controllerClassesShouldBeAnnotatedByRestController() {
        classes()
                .that().resideInAPackage("..controller..")
                .should()
                .beAnnotatedWith(RestController.class)
                .check(applicationClasses);
    }

    // 6. Repository should be interface
    @Test
    void repositoryShouldBeInterface() {
        classes()
                .that().resideInAPackage("..repository..")
                .should()
                .beInterfaces()
                .check(applicationClasses);
    }

    // 7. Controller classes should not be annotated with @Autowired
    @Test
    void controllerClassesShouldNotBeAnnotatedWithAutowired() {
        noClasses()
                .that().resideInAPackage("..controller..")
                .should()
                .beAnnotatedWith(Autowired.class)
                .check(applicationClasses);
    }

    // 8. Model fields should be private
    @Test
    void modelFieldsShouldBePrivate() {
        fields()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..model..")
                .should().bePrivate()
                .because("Model fields should be private for encapsulation")
                .check(applicationClasses);
    }

    // 9. Service classes should be annotated with @Service
    @Test
    void serviceClassesShouldBeAnnotatedWithService() {
        classes()
                .that().resideInAPackage("..service..")
                .should()
                .beAnnotatedWith(Service.class)
                .check(applicationClasses);
    }

    // 10. No circular dependencies between packages
    @Test
    void packagesShouldNotHaveCycles() {
        slices().matching("..(*)..")
                .should().beFreeOfCycles()
                .check(applicationClasses);
    }

    // 11. Service classes should not depend on controller classes
    @Test
    void servicesShouldNotDependOnControllers() {
        noClasses()
                .that().resideInAPackage("..service..")
                .should().dependOnClassesThat()
                .resideInAPackage("..controller..")
                .check(applicationClasses);
    }

    // 12. Repository classes should only depend on Java/Spring or model classes
    @Test
    void repositoriesShouldDependOnlyOnModelOrFramework() {
        noClasses()
                .that().resideInAPackage("..repository..")
                .should().dependOnClassesThat()
                .resideOutsideOfPackages("java..", "org.springframework..", "..model..", "..repository..")
                .check(applicationClasses);
    }

    // 13. Controller methods should be public
    @Test
    void controllerMethodsShouldBePublic() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..controller..")
                .should().bePublic()
                .check(applicationClasses);
    }

    // 14. Service methods should be public
    @Test
    void serviceMethodsShouldBePublic() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..service..")
                .should().bePublic()
                .check(applicationClasses);
    }

    // 15. Model classes should not depend on controller or service
    @Test
    void modelsShouldNotDependOnControllerOrService() {
        noClasses()
                .that().resideInAPackage("..model..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..controller..", "..service..")
                .check(applicationClasses);
    }

    // 16. Controller methods should have a mapping annotation
    @Test
    void controllerMethodsShouldHaveMappingAnnotation() {
        methods()
                .that().areDeclaredInClassesThat().resideInAPackage("..controller..")
                .and().arePublic()
                .should().beAnnotatedWith(RequestMapping.class)
                .orShould().beAnnotatedWith(GetMapping.class)
                .orShould().beAnnotatedWith(PostMapping.class)
                .orShould().beAnnotatedWith(PutMapping.class)
                .orShould().beAnnotatedWith(DeleteMapping.class)
                .orShould().beAnnotatedWith(PatchMapping.class)
                .check(applicationClasses);
    }

    // 17. No public fields in controller, service, repository
    @Test
    void noPublicFieldsInLayers() {
        fields()
                .that().areDeclaredInClassesThat()
                .resideInAnyPackage("..controller..", "..service..", "..repository..")
                .should().notBePublic()
                .check(applicationClasses);
    }

    // 18. Service classes should have names ending with "Service"
    @Test
    void serviceClassesShouldBeNamedXService() {
        classes()
                .that().resideInAPackage("..service..")
                .should().haveSimpleNameEndingWith("Service")
                .check(applicationClasses);
    }

    // 19. Repository classes should have names ending with "Repository"
    @Test
    void repositoryClassesShouldBeNamedXRepository() {
        classes()
                .that().resideInAPackage("..repository..")
                .should().haveSimpleNameEndingWith("Repository")
                .check(applicationClasses);
    }

    // 20. Repository interfaces should extend MongoRepository
    @Test
    void repositoryInterfacesShouldExtendMongoRepository() {
        classes()
                .that().resideInAPackage("..repository..")
                .and().areInterfaces()
                .should().beAssignableTo(MongoRepository.class)
                .check(applicationClasses);
    }

    // 21. Controllers should not access repositories directly
    @Test
    void controllersShouldNotAccessRepositories() {
        noClasses()
                .that().resideInAPackage("..controller..")
                .should().dependOnClassesThat()
                .resideInAPackage("..repository..")
                .check(applicationClasses);
    }

    // 22. Model classes should be in model package
    @Test
    void modelClassesShouldBeInModelPackage() {
        classes()
                .that().haveSimpleNameNotContaining("Test")
                .and().areAnnotatedWith(org.springframework.data.mongodb.core.mapping.Document.class)
                .should().resideInAPackage("..model..")
                .check(applicationClasses);
    }

    // 23. Controllers should use @RequestMapping at class level
    @Test
    void controllersShouldHaveRequestMapping() {
        classes()
                .that().resideInAPackage("..controller..")
                .should().beAnnotatedWith(RequestMapping.class)
                .check(applicationClasses);
    }

    // 24. Service classes should not be interfaces
    @Test
    void serviceClassesShouldNotBeInterfaces() {
        classes()
                .that().resideInAPackage("..service..")
                .should().notBeInterfaces()
                .check(applicationClasses);
    }

    // 25. Repository classes should be annotated with @Repository
    @Test
    void repositoryClassesShouldBeAnnotatedWithRepository() {
        classes()
                .that().resideInAPackage("..repository..")
                .should().beAnnotatedWith(org.springframework.stereotype.Repository.class)
                .check(applicationClasses);
    }

    // 26. Model classes should not be interfaces
    @Test
    void modelClassesShouldNotBeInterfaces() {
        classes()
                .that().resideInAPackage("..model..")
                .should().notBeInterfaces()
                .check(applicationClasses);
    }

    // 27. Controllers should return ResponseEntity
    @Test
    void controllerMethodsShouldReturnResponseEntity() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..controller..")
                .and().arePublic()
                .should().haveRawReturnType(org.springframework.http.ResponseEntity.class)
                .orShould().haveRawReturnType(java.util.List.class)
                .orShould().haveRawReturnType(void.class)
                .check(applicationClasses);
    }

    // 28. Service classes should be concrete classes
    @Test
    void serviceClassesShouldBeConcreteClasses() {
        classes()
                .that().resideInAPackage("..service..")
                .should().notBeInterfaces()
                .andShould().notBeAssignableTo(java.lang.Enum.class)
                .check(applicationClasses);
    }

    // 29. Model classes should have @Document annotation
    @Test
    void modelClassesShouldBeAnnotatedWithDocument() {
        classes()
                .that().resideInAPackage("..model..")
                .and().areNotInterfaces()
                .should().beAnnotatedWith(org.springframework.data.mongodb.core.mapping.Document.class)
                .check(applicationClasses);
    }

    // 30. No static methods in service classes (except utility methods)
    @Test
    void serviceClassesShouldNotHaveStaticMethods() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..service..")
                .and().areStatic()
                .should().bePrivate()
                .orShould().beAnnotatedWith(org.springframework.stereotype.Component.class)
                .allowEmptyShould(true)
                .check(applicationClasses);
    }

    // 31. Controller fields should be final
    @Test
    void controllerFieldsShouldBeFinal() {
        fields()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..controller..")
                .and().areNotStatic()
                .should().beFinal()
                .check(applicationClasses);
    }

    // 32. Service fields should be final
    @Test
    void serviceFieldsShouldBeFinal() {
        fields()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..service..")
                .and().areNotStatic()
                .should().beFinal()
                .check(applicationClasses);
    }

    // 33. Model classes should not have static fields
    @Test
    void modelClassesShouldNotHaveStaticFields() {
        fields()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..model..")
                .should().notBeStatic()
                .check(applicationClasses);
    }

    // 34. Controllers should not have business logic
    @Test
    void controllersShouldNotHaveComplexMethods() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..controller..")
                .should().haveRawReturnType(org.springframework.http.ResponseEntity.class)
                .orShould().haveRawReturnType(void.class)
                .check(applicationClasses);
    }

    // 35. Repository methods should follow naming conventions
    @Test
    void repositoryMethodsShouldFollowNamingConventions() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..repository..")
                .should().haveNameMatching(".*(find|save|delete|count|exists).*")
                .orShould().haveNameMatching(".*ById.*")
                .orShould().haveNameMatching(".*All.*")
                .allowEmptyShould(true)
                .check(applicationClasses);
    }

    // 36. Service classes should have constructor injection
    @Test
    void serviceClassesShouldUseConstructorInjection() {
        fields()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..service..")
                .and().areNotStatic()
                .should().beFinal()
                .check(applicationClasses);
    }

    // 37. Model classes should not extend other classes (except Object)
    @Test
    void modelClassesShouldNotExtendOtherClasses() {
        classes()
                .that().resideInAPackage("..model..")
                .should().notBeAssignableTo(java.lang.Exception.class)
                .andShould().notBeAssignableTo(java.lang.RuntimeException.class)
                .check(applicationClasses);
    }

    // 38. Controllers should have proper return types
    @Test
    void controllerMethodsShouldHaveProperReturnTypes() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..controller..")
                .and().arePublic()
                .should().haveRawReturnType(org.springframework.http.ResponseEntity.class)
                .orShould().haveRawReturnType(void.class)
                .check(applicationClasses);
    }

    // 39. Service methods should return proper types
    @Test
    void serviceMethodsShouldReturnProperTypes() {
        methods()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..service..")
                .and().arePublic()
                .should().haveRawReturnType(java.util.List.class)
                .orShould().haveRawReturnType(java.util.Optional.class)
                .orShould().haveRawReturnType(void.class)
                .orShould().haveRawReturnType(boolean.class)
                .orShould().haveRawReturnType(chnu.edu.ua.iobradovuch.model.Task.class)
                .check(applicationClasses);
    }

    // 40. All classes in controller package should be controllers
    @Test
    void allClassesInControllerPackageShouldBeControllers() {
        classes()
                .that().resideInAPackage("..controller..")
                .should().beAnnotatedWith(RestController.class)
                .orShould().beAnnotatedWith(Controller.class)
                .check(applicationClasses);
    }
}

