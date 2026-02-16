package org.example.atlassian;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class RouterTest {

    private Router router;

    @BeforeEach
    void init() {
        router = new Router();
    }

    @Test
    void testBasicRoute() {
        router.addRoute("/foo", "fooHandler");
        assertEquals("fooHandler", router.call("/foo"));
        assertNull(router.call("/bar"));
    }

    @Test
    void testWildCard() {
        router.addRoute("/user/*", "WildcardHandler");
        assertEquals("WildcardHandler", router.call("/user/123"));
        assertEquals("WildcardHandler", router.call("/user/john"));
    }
}
