package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Disabled("Prepare the public catalog JSON and its validator at startup")
class CatalogSnapshotTest {
    @Test
    void serializesEachEntryAtStartupButNeverDuringLookup() throws Exception {
        var mapper = spy(new ObjectMapper());
        var catalog = new CatalogController(mapper, "");
        verify(mapper, times(2)).writeValueAsBytes(any(CatalogController.Detail.class));
        clearInvocations(mapper);

        var first = catalog.detail("JAVA-CORE");
        var repeat = catalog.detail(" java-core ");
        assertEquals("JAVA-CORE", new ObjectMapper().readTree(first.getBody()).get("code").asText());
        assertEquals(MediaType.APPLICATION_JSON, first.getHeaders().getContentType());
        assertArrayEquals(first.getBody(), repeat.getBody());
        assertNotNull(first.getHeaders().getETag());
        assertEquals(first.getHeaders().getETag(), repeat.getHeaders().getETag());
        assertEquals(404, catalog.detail("missing").getStatusCode().value());
        verifyNoInteractions(mapper);
    }

    @Test
    void theSameRepresentationKeepsItsTagAcrossInstances() throws Exception {
        var mapper = new ObjectMapper();
        var first = new CatalogController(mapper, "").detail("JAVA-CORE");
        var same = new CatalogController(mapper.copy(), "").detail("JAVA-CORE");
        var formatted = new CatalogController(mapper.copy().enable(SerializationFeature.INDENT_OUTPUT), "")
                .detail("JAVA-CORE");

        assertArrayEquals(first.getBody(), same.getBody());
        assertEquals(first.getHeaders().getETag(), same.getHeaders().getETag());
        assertNotEquals(first.getHeaders().getETag(), formatted.getHeaders().getETag());
        assertEquals(mapper.readTree(first.getBody()), mapper.readTree(formatted.getBody()));
    }
}
