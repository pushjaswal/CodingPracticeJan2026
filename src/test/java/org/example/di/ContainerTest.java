package org.example.di;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.di.Container;
import org.junit.jupiter.api.Test;

class ContainerTest {

    public static class ServiceC {

        public ServiceC() {
        }
    }

    public static class ServiceB {

        final ServiceC c;

        public ServiceB(ServiceC c) {
            this.c = c;
        }
    }

    public static class ServiceA {

        final ServiceB b;

        public ServiceA(ServiceB b) {
            this.b = b;
        }
    }

    // Circular Dependency Classes
    public static class ServiceY {

        public ServiceY(ServiceX x) {
        } // Needs X
    }

    public static class ServiceX {

        public ServiceX(ServiceY y) {
        } // Needs Y
    }

    @Test
    void testRecursiveInjection() {
        Container container = new Container();
        ServiceA a = container.getBean(ServiceA.class);

        assertNotNull(a);
        assertNotNull(a.b);
        assertNotNull(a.b.c);

        // Singleton check
        assertSame(a, container.getBean(ServiceA.class));
    }

    @Test
    void testCircularDependency() {
        Container container = new Container();

        // This should fail with RuntimeException -> "Circular Dependency Detected"
        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            container.getBean(ServiceX.class);
        });

        // Traverse to root cause
        Throwable root = ex;
        while (root.getCause() != null) {
            root = root.getCause();
        }

        System.out.println("Root Cause: " + root.getMessage());
        assertTrue(root.getMessage().contains("Circular Dependency Detected"),
                "Expected 'Circular Dependency Detected' but got: " + root.getMessage());
    }

    @Test
    void testPrototypeScope() {
        Container container = new Container();
        // Register ServiceC as PROTOTYPE
        container.register(ServiceC.class, Container.Scope.PROTOTYPE);

        ServiceC c1 = container.getBean(ServiceC.class);
        ServiceC c2 = container.getBean(ServiceC.class);

        assertNotNull(c1);
        assertNotNull(c2);

        // This assertion checks if Prototype returns different objects
        if (c1 == c2) {
            throw new RuntimeException("Prototypes should be different instances! Found same object.");
        }

        // Verify Service A (Singleton default) is still Singleton
        ServiceA a1 = container.getBean(ServiceA.class);
        ServiceA a2 = container.getBean(ServiceA.class);
        assertSame(a1, a2, "Singletons should still be cached");
    }
}
