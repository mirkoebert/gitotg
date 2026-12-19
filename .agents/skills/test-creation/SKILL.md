---
name: test-creation
description: define some coding guidelines to improve test quality
---

# Write tests
- Use Mockito in tests for mock and spy
        - prefer mockitobean over mock
        - prefer MockitoSpyBean over spy
- Use assertJ
- Use Autowire for dependency injection in the tests
- check for log messages should only check that a log message is written and not checking the log message content
