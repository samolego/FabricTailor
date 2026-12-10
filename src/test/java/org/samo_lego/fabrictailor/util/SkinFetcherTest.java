package org.samo_lego.fabrictailor.util;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.samo_lego.fabrictailor.FabricTailor;
import org.samo_lego.fabrictailor.config.TailorConfig;

import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkinFetcherTest {

    @BeforeAll
    static void setUp() {
        // Logging.debug reads the global config
        FabricTailor.config = new TailorConfig();
    }

    @Test
    void validReplyIsSuccess() {
        var result = SkinFetcher.getSkinFromReplyResult("{\"value\":\"abc\",\"signature\":\"sig\"}");

        assertTrue(result.isSuccess());
        assertEquals(SkinFetcher.Failure.NONE, result.failure());
        var property = result.skin().orElseThrow();
        assertEquals("textures", property.name());
        assertEquals("abc", property.value());
        assertEquals("sig", property.signature());
    }

    @Test
    void nullReplyIsInvalidNotNetwork() {
        // urlRequest returns null on a non-200 response (API error / rate limit)
        var result = SkinFetcher.getSkinFromReplyResult(null);

        assertFalse(result.isSuccess());
        assertEquals(SkinFetcher.Failure.INVALID_OR_REJECTED, result.failure());
    }

    @Test
    void errorReplyIsInvalidNotNetwork() {
        var result = SkinFetcher.getSkinFromReplyResult("{\"error\":\"rate limited\"}");

        assertFalse(result.isSuccess());
        assertEquals(SkinFetcher.Failure.INVALID_OR_REJECTED, result.failure());
    }

    @Test
    void malformedReplyIsInvalidInsteadOfThrowing() {
        // Previously split(...)[1] threw ArrayIndexOutOfBoundsException,
        // which killed the background task without any feedback to the player
        var result = SkinFetcher.getSkinFromReplyResult("{\"foo\":1}");

        assertFalse(result.isSuccess());
        assertEquals(SkinFetcher.Failure.INVALID_OR_REJECTED, result.failure());
    }

    @Test
    void ioFailureIsNetworkFailure() {
        // e.g. UnknownHostException/ConnectException when the server is offline
        var result = SkinFetcher.networkFailure("Failed to fetch skin from URL: https://example.invalid/skin.png",
                new UnknownHostException("api.mineskin.org"));

        assertFalse(result.isSuccess());
        assertEquals(SkinFetcher.Failure.NETWORK_OR_UPLOAD_FAILED, result.failure());
    }

    @Test
    void missingSkinFileIsInvalidNotNetwork() {
        var result = SkinFetcher.setSkinFromFileResult("C:/nonexistent/skin.png", false);

        assertFalse(result.isSuccess());
        assertEquals(SkinFetcher.Failure.INVALID_OR_REJECTED, result.failure());
    }

    @Test
    void fetchResultRejectsInconsistentStates() {
        assertThrows(IllegalArgumentException.class,
                () -> SkinFetcher.FetchResult.failure(SkinFetcher.Failure.NONE));
        assertThrows(IllegalArgumentException.class,
                () -> new SkinFetcher.FetchResult(java.util.Optional.empty(), SkinFetcher.Failure.NONE));
    }

    @Test
    void optionalAccessorsStillWork() {
        assertTrue(SkinFetcher.getSkinFromReply("{\"value\":\"abc\",\"signature\":\"sig\"}").isPresent());
        assertTrue(SkinFetcher.getSkinFromReply(null).isEmpty());
        assertTrue(SkinFetcher.getSkinFromReply("{\"foo\":1}").isEmpty());
    }
}
