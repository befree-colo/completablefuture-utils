# CompletableFuture Utils

## Overview
A simple library that has some utility classes to help with using CompletableFutures.

## Building the jar file
After cloning the repository simply run
```
gradlew jar
```

## Usage

### CompletableFutureExecutorService
Here is an example:
```
  ExecutorService executorService = Executors.newSingleThreadExecutor();
  CompletableFutureExecutorService completableFutureExecutorService = new CompletableFutureExecutorServiceImpl(executorService);
  CompletableFuture<?> completableFuture = completableFutureExecutorService.submit(() -> System.out.println("Hello World!"));
  System.out.println("Started runnable");
  completableFuture.whenComplete((v, ex) -> System.out.println("whenComplete works!"));
```

Check out the JUnit for more examples: CompletableFutureExecutorServiceImplTest.java

### CompletableFutureScheduledExecutorService

Check out the JUnit for more examples: CompletableFutureScheduledExecutorServiceImplTest.java
