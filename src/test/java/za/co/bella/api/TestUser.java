package za.co.bella.api;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** A brand-new user with unique details, generated fresh on every run. */
public final class TestUser {

    public final String firstName;
    public final String lastName;
    public final String email;
    public final String password;

    private TestUser(String firstName, String lastName, String email, String password) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.password = password;
    }

    public static TestUser generate() {
        long now = System.currentTimeMillis();
        String unique = now + UUID.randomUUID().toString().substring(0, 4);
        return new TestUser(
                "Api" + randomLetters(5),              // letters only - the site rejects digits in names
                "Tester",                              // last name (letters only)
                "api." + unique + "@example.com",      // email must always be unique
                "P@ssw0rd" + (now % 10000) + "!");     // upper, lower, digit and special char
    }

    private static String randomLetters(int length) {
        String letters = "abcdefghijklmnopqrstuvwxyz";
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < length; i++) {
            result.append(letters.charAt(ThreadLocalRandom.current().nextInt(letters.length())));
        }
        return result.toString();
    }
}
