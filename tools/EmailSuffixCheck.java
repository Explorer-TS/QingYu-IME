import com.local.qingyuime.ime.EmailSuffixes;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EmailSuffixCheck {
    public static void main(String[] args) {
        Map<String, Integer> counts = new HashMap<>();
        List<String> ranked = EmailSuffixes.ranked(counts);
        assertFirst(ranked, "qq.com");
        if (!ranked.contains("gmail.com")) throw new AssertionError("missing gmail.com");
        if (!"QQ邮箱".equals(EmailSuffixes.labelFor("qq.com"))) {
            throw new AssertionError("QQ label");
        }

        counts.put("gmail.com", 2);
        assertFirst(EmailSuffixes.ranked(counts), "gmail.com");

        counts.put("qq.com", 2);
        assertFirst(EmailSuffixes.ranked(counts), "qq.com"); // tie keeps default order

        counts.put("outlook.com", 5);
        assertFirst(EmailSuffixes.ranked(counts), "outlook.com");

        // A custom suffix that has not been used yet is offered first, even
        // above heavily used defaults. After one use it ranks normally.
        Map<String, Integer> customCounts = new HashMap<>();
        customCounts.put("qq.com", 5);
        java.util.List<String> custom = Arrays.asList("me@company.com");
        assertFirst(EmailSuffixes.ranked(customCounts, custom), "company.com");
        customCounts.put("company.com", 1);
        assertFirst(EmailSuffixes.ranked(customCounts, custom), "qq.com");
        if (!"company.com".equals(EmailSuffixes.suffixFromEntry("me@company.com"))) {
            throw new AssertionError("custom email parsing");
        }
        if (EmailSuffixes.suffixFromEntry("not an email") != null) {
            throw new AssertionError("invalid custom email accepted");
        }

        System.out.println("EmailSuffixCheck OK");
    }

    private static void assertFirst(List<String> ranked, String expected) {
        if (ranked.isEmpty() || !expected.equals(ranked.get(0))) {
            throw new AssertionError("first=" + (ranked.isEmpty() ? "<empty>" : ranked.get(0))
                    + " expected=" + expected);
        }
    }
}
