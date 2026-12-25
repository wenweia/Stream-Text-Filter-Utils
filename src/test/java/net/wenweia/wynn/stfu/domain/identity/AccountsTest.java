package net.wenweia.wynn.stfu.domain.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

class AccountsTest {

    @Test
    void theMembersOfAGuild() {
        String guild =
                """
                {"name": "Guild", "members": {
                  "total": 3,
                  "owner": {"Alice": {"online": true}},
                  "chief": {},
                  "recruit": {"Bob": {"online": false}, "Carol": {"online": false}}}}
                """;
        assertEquals(
                List.of("Alice", "Bob", "Carol"),
                Accounts.namesIn(JsonParser.parseString(guild).getAsJsonObject()));
    }
}
