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

        // need to wait for the Callable to finish or the test will finish first
        completableFuture.get(100, TimeUnit.MILLISECONDS);
```

Check out the JUnit for more examples: <a href="src/main/test/java/org/bitbucket/befree/cfutils/CompletableFutureExecutorServiceImplTest.java">CompletableFutureExecutorServiceImplTest.java</a>

### CompletableFutureScheduledExecutorService

Check out the JUnit for more examples: <a href="src/main/test/java/org/bitbucket/befree/cfutils/CompletableFutureScheduledExecutorServiceImplTest.java">CompletableFutureScheduledExecutorServiceImplTest.java</a>
