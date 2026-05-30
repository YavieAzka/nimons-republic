package bananarep;

import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.assertNotNull;

public class AppTest {
    @Test
    void testAppInitialization() {
        BananaRepublicApp app = new BananaRepublicApp();
        assertNotNull(app);
    }
}
