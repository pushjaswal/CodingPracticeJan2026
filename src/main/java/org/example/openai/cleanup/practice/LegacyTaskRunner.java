package org.example.openai.cleanup.practice;

/**
 * ╔════════════════════════════════════════════════════════════════════╗
 * ║                    FINAL PRACTICE EXERCISE                         ║
 * ╠════════════════════════════════════════════════════════════════════╣
 * ║                                                                    ║
 * ║  SCENARIO: This is a task runner that executes different types     ║
 * ║  of tasks (build, test, deploy, lint) with different executors.    ║
 * ║                                                                    ║
 * ║  YOUR MISSION:                                                     ║
 * ║  1. Find all code smells (aim for 12+) - 5 minutes                ║
 * ║  2. Identify SOLID violations - 2 minutes                         ║
 * ║  3. Propose patterns to use - explain out loud                    ║
 * ║  4. Implement clean version - 20 minutes                          ║
 * ║                                                                    ║
 * ║  HINTS:                                                            ║
 * ║  - Task types → Command pattern                                   ║
 * ║  - Lifecycle hooks (before/after) → Observer or Template Method   ║
 * ║  - Output handling → Strategy pattern                             ║
 * ║                                                                    ║
 * ╚════════════════════════════════════════════════════════════════════╝
 */
public class LegacyTaskRunner {

    public static int tasksRun = 0;
    public static int tasksFailed = 0;
    public static long totalTimeMs = 0;

    public String runTask(String taskType, String target, String outputMode) {
        long startTime = System.currentTimeMillis();
        tasksRun++;

        // Before hooks
        System.out.println("=== Starting task: " + taskType + " ===");
        if (taskType.equals("deploy")) {
            System.out.println("WARNING: Deploy task - notifying team...");
            // Send Slack notification
            System.out.println("Slack: Deployment starting for " + target);
        }

        String result;

        if (taskType.equals("build")) {
            // Build task
            System.out.println("Building " + target + "...");
            try {
                Thread.sleep(100); // Simulate work
            } catch (InterruptedException e) {
                // ignore
            }

            // Check for build errors (simulated)
            if (target.contains("broken")) {
                tasksFailed++;
                result = "BUILD FAILED: Compilation errors in " + target;
            } else {
                result = "BUILD SUCCESS: " + target + " compiled";
            }

        } else if (taskType.equals("test")) {
            // Test task
            System.out.println("Running tests for " + target + "...");
            try {
                Thread.sleep(150); // Tests take longer
            } catch (InterruptedException e) {
                // ignore
            }

            int testCount = target.length() * 10; // Fake test count
            int passed = (int)(testCount * 0.95);
            int failed = testCount - passed;

            if (failed > 0) {
                tasksFailed++;
                result = "TESTS: " + passed + "/" + testCount + " passed, " + failed + " failed";
            } else {
                result = "TESTS: All " + testCount + " tests passed!";
            }

        } else if (taskType.equals("deploy")) {
            // Deploy task
            System.out.println("Deploying " + target + "...");

            // Check environment
            if (!target.contains("prod") && !target.contains("staging") && !target.contains("dev")) {
                tasksFailed++;
                result = "DEPLOY FAILED: Unknown environment in " + target;
            } else {
                try {
                    Thread.sleep(200); // Deploy is slow
                } catch (InterruptedException e) {
                    // ignore
                }
                result = "DEPLOY SUCCESS: " + target + " is live!";
            }

        } else if (taskType.equals("lint")) {
            // Lint task
            System.out.println("Linting " + target + "...");
            try {
                Thread.sleep(50); // Fast
            } catch (InterruptedException e) {
                // ignore
            }

            int warnings = target.hashCode() % 20;
            if (warnings < 0) warnings = -warnings;

            if (warnings > 10) {
                result = "LINT: " + warnings + " warnings found - please fix!";
            } else {
                result = "LINT: " + warnings + " warnings (acceptable)";
            }

        } else if (taskType.equals("clean")) {
            // Clean task
            System.out.println("Cleaning " + target + "...");
            result = "CLEAN: Removed build artifacts from " + target;

        } else {
            tasksFailed++;
            result = "UNKNOWN TASK: " + taskType;
        }

        // After hooks
        long elapsed = System.currentTimeMillis() - startTime;
        totalTimeMs += elapsed;

        if (taskType.equals("deploy") && result.contains("SUCCESS")) {
            System.out.println("Slack: Deployment completed for " + target);
            // Record deployment metric
            System.out.println("Metrics: deployment_count +1");
        }

        // Format output based on mode
        String output;
        if (outputMode.equals("json")) {
            output = "{\"task\":\"" + taskType + "\",\"result\":\"" + result + "\",\"timeMs\":" + elapsed + "}";
        } else if (outputMode.equals("xml")) {
            output = "<task><type>" + taskType + "</type><result>" + result + "</result><time>" + elapsed + "</time></task>";
        } else if (outputMode.equals("verbose")) {
            output = "Task: " + taskType + "\n" +
                     "Target: " + target + "\n" +
                     "Result: " + result + "\n" +
                     "Time: " + elapsed + "ms\n" +
                     "Total tasks: " + tasksRun + ", Failed: " + tasksFailed;
        } else {
            output = result + " (" + elapsed + "ms)";
        }

        System.out.println(output);
        return output;
    }

    // Run multiple tasks - even more issues here
    public void runPipeline(String[] tasks, String target, String outputMode) {
        System.out.println(">>> Starting pipeline with " + tasks.length + " tasks <<<");
        for (String task : tasks) {
            String result = runTask(task, target, outputMode);
            if (result.contains("FAILED")) {
                System.out.println("!!! Pipeline aborted due to failure !!!");
                return;
            }
        }
        System.out.println(">>> Pipeline completed successfully <<<");
    }

    public static void main(String[] args) {
        LegacyTaskRunner runner = new LegacyTaskRunner();

        // Single tasks
        runner.runTask("build", "my-app", "simple");
        runner.runTask("test", "my-app", "verbose");
        runner.runTask("deploy", "my-app-prod", "json");

        // Pipeline
        runner.runPipeline(
            new String[]{"clean", "build", "test", "deploy"},
            "my-service-staging",
            "simple"
        );

        System.out.println("\n=== Final Stats ===");
        System.out.println("Total tasks: " + tasksRun);
        System.out.println("Failed: " + tasksFailed);
        System.out.println("Total time: " + totalTimeMs + "ms");
    }
}
