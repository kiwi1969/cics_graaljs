package com.kiwi1969.graaljs;

import org.junit.jupiter.api.Test;

public class SanityTest {
    @Test
    void runSanityCheck() {
        // Triggers your main method to verify GraalJS loads successfully - prints version info to console
        JavaScript.main(new String[]{""});
    }
}
