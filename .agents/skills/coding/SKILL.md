---
name: coding
description: define some coding guidelines to improve code quality
---

# Write code and tests
- use Java functional interfaces instead of classes with private constructors
- make method parameter final
- final internal objects 
- use JSpecify annoations for method parameters and return values
- use Spring stereotypes
- use Lombock annotations like RequiredArgsConstructor for dependency injection
- prefer Java streams instead of loops
- add log statements in service methods at the beginning and at the end
- use Lombock annotations
- use Spring Boot annotations
- prefer Java records
- use package by feature approach
- use default access modifier for classes and methods if possible
- allowed to add dependencies from 
        - Spring Boot
        - Apache
- null check clause should contain a log message
- Catch blocks should contain a log message
- try to use larger try blocks by combining following try blocks
- at the end: format the code `mvnd spotless:apply`
- KISS
