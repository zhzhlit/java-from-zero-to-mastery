package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("Implement configured catalog snapshots first")
class CatalogSourceTest {
    private static final String LESSON = """
            {"id":"first","title":"Introduction","durationMinutes":30}
            """;
    private static final String DETAIL = """
            {"code":"CUSTOM","title":"From a file","level":"CORE","lessons":[%s]}
            """.formatted(LESSON);
    @TempDir Path work;

    @Test
    void rejectsInvalidConfiguredFileInsteadOfFallingBack() throws Exception {
        var mapper = new ObjectMapper();
        var file = work.resolve("catalog.json");
        assertThrows(IOException.class, () -> new CatalogController(mapper, file.toString()));
        for (String json : List.of("null", "[]", "[{}]", "[" + DETAIL + "," + DETAIL + "]",
                "[" + DETAIL + "] []", "[" + DETAIL.replace(LESSON, LESSON + "," + LESSON) + "]",
                "[" + DETAIL.replace("30", "0") + "]", "[" + DETAIL.replace("30", "30.5") + "]",
                "[" + DETAIL.replace("30", "\"30\"") + "]", "[" + DETAIL.replace("CUSTOM", "custom") + "]")) {
            Files.writeString(file, json);
            assertThrows(IOException.class, () -> new CatalogController(mapper, file.toString()), json);
        }
    }

    @Test
    void rejectsAnOversizedFileBeforeParsingIt() throws Exception {
        Path file = Files.write(work.resolve("large.json"), new byte[1024 * 1024 + 1]);
        var failure = assertThrows(IOException.class, () -> CatalogSource.read(new ObjectMapper(), file));
        assertTrue(failure.getMessage().contains("1 MiB"));
    }
}
