package automated_testing.practice_20_1_practice_ParallelExecutionTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

public class ParallelTest {
    @Test
    @Execution(ExecutionMode.CONCURRENT)
    void test1() throws InterruptedException {
        runTest("test1");
    }

    @Test
    void test2() throws InterruptedException {
        runTest("test2");
    }

    @Test
    void test3() throws InterruptedException {
        runTest("test3");
    }

    @Test
    void test4() throws InterruptedException {
        runTest("test4");
    }

    @Test
    void test5() throws InterruptedException {
        runTest("test5");
    }

    private void runTest(String testName) throws InterruptedException {
        System.out.println("[" + Thread.currentThread().getName() + "] START " + testName);
        Thread.sleep(2000); // simulate long task
        System.out.println("[" + Thread.currentThread().getName() + "] END " + testName);
    }
}
