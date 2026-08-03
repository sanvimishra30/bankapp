package com.interview.bankapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the application.
 *
 * @SpringBootApplication is actually THREE annotations combined into one:
 *   1. @Configuration     -> this class can define Spring beans
 *   2. @EnableAutoConfiguration -> Spring Boot auto-configures beans based on
 *                                  what's on the classpath (e.g. it sees H2 + JPA
 *                                  jars and auto-configures a DataSource + EntityManager)
 *   3. @ComponentScan     -> Spring scans this package and sub-packages for
 *                                  classes annotated with @Component, @Service,
 *                                  @Repository, @RestController, and registers them
 *                                  as "beans" in the Spring container (IoC container)
 *
 * INTERVIEW TALKING POINT: This is where you explain Inversion of Control (IoC).
 * Instead of YOU writing "new AccountService()" everywhere, Spring creates and
 * manages these objects for you, and "injects" them wherever needed (@Autowired
 * or constructor injection). This is Dependency Injection (DI).
 */
@SpringBootApplication
public class BankAppApplication {

    public static void main(String[] args) {
        // This single line:
        // 1. Starts the embedded Tomcat server
        // 2. Creates the Spring ApplicationContext (the IoC container)
        // 3. Scans and registers all @Component/@Service/@Repository/@RestController beans
        // 4. Wires up the H2 database and JPA
        SpringApplication.run(BankAppApplication.class, args);
    }
}
