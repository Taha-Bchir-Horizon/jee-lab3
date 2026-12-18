package edu.campus.library;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryApiV3Test {

    static final String BASE = System.getProperty("api.base", "http://localhost:8080/library-v3");
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final AtomicLong SEQ = new AtomicLong(System.currentTimeMillis() % 1_000_000_000L);

    private static String basic(String user, String password) {
        String token = Base64.getEncoder()
                .encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
        return "Basic " + token;
    }

    private static final String STAFF_AUTH = basic("librarian", "change-me");
    private static final String MEMBER_AUTH = basic("student", "change-me");
    private static final String BAD_AUTH = basic("librarian", "wrong-password");

    private static String nextIsbn() {
        long n = 9780000000000L + (SEQ.incrementAndGet() % 9_999_999_999L);
        return Long.toString(n);
    }

    private static String nextEmail(String prefix) {
        return prefix + "-" + SEQ.incrementAndGet() + "@campus.edu";
    }

    private static HttpResponse<String> send(String method, String path, String jsonBody, String authHeader)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(BASE + path));
        if (authHeader != null) {
            builder.header("Authorization", authHeader);
        }
        if (jsonBody != null) {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static long extractId(String json) {
        Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(json);
        assertTrue(matcher.find(), "Expected numeric id in response: " + json);
        return Long.parseLong(matcher.group(1));
    }

    private static long createBook(String title) throws Exception {
        HttpResponse<String> response = send("POST", "/api/books",
                "{\"title\":\"" + title + "\",\"author\":\"Test Author\",\"isbn\":\"" + nextIsbn() + "\"}",
                STAFF_AUTH);
        assertEquals(201, response.statusCode(), response.body());
        return extractId(response.body());
    }

    private static long createMember(String name, String emailPrefix) throws Exception {
        HttpResponse<String> response = send("POST", "/api/members",
                "{\"name\":\"" + name + "\",\"email\":\"" + nextEmail(emailPrefix) + "\"}",
                STAFF_AUTH);
        assertEquals(201, response.statusCode(), response.body());
        return extractId(response.body());
    }

    private static void assertProblemJson(HttpResponse<String> response, int expectedStatus) {
        assertEquals(expectedStatus, response.statusCode(), response.body());
        String contentType = response.headers().firstValue("Content-Type").orElse("");
        assertTrue(contentType.contains("application/problem+json"),
                "Expected application/problem+json but got: " + contentType);
        assertTrue(response.body().contains("\"status\":" + expectedStatus), response.body());
        assertTrue(response.body().contains("\"title\""), response.body());
        assertTrue(response.body().contains("\"type\""), response.body());
    }

    @Test
    void authenticationAndAuthorizationEnforced() throws Exception {
        long bookId = createBook("Secured Book");

        // Unauthenticated -> 401
        HttpResponse<String> noAuth = send("POST", "/api/books",
                "{\"title\":\"No Auth\",\"author\":\"A\",\"isbn\":\"" + nextIsbn() + "\"}", null);
        assertEquals(401, noAuth.statusCode(), noAuth.body());

        // Wrong password -> 401
        HttpResponse<String> badAuth = send("POST", "/api/books",
                "{\"title\":\"Bad Auth\",\"author\":\"A\",\"isbn\":\"" + nextIsbn() + "\"}", BAD_AUTH);
        assertEquals(401, badAuth.statusCode(), badAuth.body());

        // Student (MEMBER) cannot delete or create books -> 403
        HttpResponse<String> studentCreate = send("POST", "/api/books",
                "{\"title\":\"Student Book\",\"author\":\"A\",\"isbn\":\"" + nextIsbn() + "\"}", MEMBER_AUTH);
        assertEquals(403, studentCreate.statusCode(), studentCreate.body());

        HttpResponse<String> studentDelete = send("DELETE", "/api/books/" + bookId, null, MEMBER_AUTH);
        assertEquals(403, studentDelete.statusCode(), studentDelete.body());

        // Public catalog remains readable -> 200
        HttpResponse<String> publicGet = send("GET", "/api/books/" + bookId, null, null);
        assertEquals(200, publicGet.statusCode(), publicGet.body());
    }

    @Test
    void programmaticLoanOwnershipEnforced() throws Exception {
        long b1 = createBook("Owned By Student");
        long b2 = createBook("Owned By Other");
        long studentMember = createMember("student", "student-own");
        long otherMember = createMember("Other Reader", "other");

        HttpResponse<String> studentLoan = send("POST", "/api/loans",
                "{\"bookId\":" + b1 + ",\"memberId\":" + studentMember + "}", MEMBER_AUTH);
        assertEquals(201, studentLoan.statusCode(), studentLoan.body());
        long studentLoanId = extractId(studentLoan.body());

        HttpResponse<String> otherLoan = send("POST", "/api/loans",
                "{\"bookId\":" + b2 + ",\"memberId\":" + otherMember + "}", STAFF_AUTH);
        assertEquals(201, otherLoan.statusCode(), otherLoan.body());
        long otherLoanId = extractId(otherLoan.body());

        // Student cannot return someone else's loan -> 403 problem+json
        HttpResponse<String> forbiddenReturn = send("POST", "/api/loans/" + otherLoanId + "/return", null, MEMBER_AUTH);
        assertProblemJson(forbiddenReturn, 403);

        // Student can return their own loan -> 200
        HttpResponse<String> ownReturn = send("POST", "/api/loans/" + studentLoanId + "/return", null, MEMBER_AUTH);
        assertEquals(200, ownReturn.statusCode(), ownReturn.body());
    }

    @Test
    void createValidBookReturns201WithLocation() throws Exception {
        String isbn = nextIsbn();
        HttpResponse<String> response = send("POST", "/api/books",
                "{\"title\":\"The Botany of Desire\",\"author\":\"Michael Pollan\",\"isbn\":\"" + isbn + "\"}",
                STAFF_AUTH);

        assertEquals(201, response.statusCode(), response.body());
        String location = response.headers().firstValue("Location").orElse(null);
        assertNotNull(location);
        assertTrue(location.contains("/api/books/"), location);
        assertTrue(response.body().contains("\"available\":true"), response.body());

        long id = extractId(response.body());
        HttpResponse<String> fetched = send("GET", "/api/books/" + id, null, null);
        assertEquals(200, fetched.statusCode(), fetched.body());
    }

    @Test
    void createBookWithBlankTitleReturns400() throws Exception {
        HttpResponse<String> response = send("POST", "/api/books",
                "{\"title\":\"\",\"author\":\"Michael Pollan\",\"isbn\":\"" + nextIsbn() + "\"}",
                STAFF_AUTH);

        assertProblemJson(response, 400);
        assertTrue(response.body().contains("\"errors\""), response.body());
    }

    @Test
    void unknownBookIdReturns404() throws Exception {
        HttpResponse<String> response = send("GET", "/api/books/999999", null, null);
        assertProblemJson(response, 404);
    }

    @Test
    void updateAndDeleteBookWork() throws Exception {
        long id = createBook("Original Title");
        String updatedIsbn = nextIsbn();

        HttpResponse<String> updated = send("PUT", "/api/books/" + id,
                "{\"title\":\"Updated Title\",\"author\":\"Joshua Bloch\",\"isbn\":\"" + updatedIsbn + "\"}",
                STAFF_AUTH);
        assertEquals(200, updated.statusCode(), updated.body());
        assertTrue(updated.body().contains("Updated Title"), updated.body());

        HttpResponse<String> deleted = send("DELETE", "/api/books/" + id, null, STAFF_AUTH);
        assertEquals(204, deleted.statusCode(), deleted.body());

        HttpResponse<String> afterDelete = send("GET", "/api/books/" + id, null, null);
        assertProblemJson(afterDelete, 404);
    }

    @Test
    void memberEndpointsAndValidationWork() throws Exception {
        long memberId = createMember("Grace Hopper", "grace");
        assertTrue(memberId > 0);

        HttpResponse<String> list = send("GET", "/api/members", null, STAFF_AUTH);
        assertEquals(200, list.statusCode(), list.body());

        HttpResponse<String> invalid = send("POST", "/api/members",
                "{\"name\":\"Bad Email\",\"email\":\"not-an-email\"}", STAFF_AUTH);
        assertProblemJson(invalid, 400);
    }

    @Test
    void borrowTwiceReturns409AndFourthLoanReturns409() throws Exception {
        long bookId = createBook("DDIA");
        long m1 = createMember("Member One", "m1");
        long m2 = createMember("Member Two", "m2");

        assertEquals(201, send("POST", "/api/loans",
                "{\"bookId\":" + bookId + ",\"memberId\":" + m1 + "}", STAFF_AUTH).statusCode());

        HttpResponse<String> second = send("POST", "/api/loans",
                "{\"bookId\":" + bookId + ",\"memberId\":" + m2 + "}", STAFF_AUTH);
        assertProblemJson(second, 409);

        long heavyReader = createMember("Heavy Reader", "heavy");
        long b1 = createBook("B1");
        long b2 = createBook("B2");
        long b3 = createBook("B3");
        long b4 = createBook("B4");

        assertEquals(201, send("POST", "/api/loans", "{\"bookId\":" + b1 + ",\"memberId\":" + heavyReader + "}", STAFF_AUTH).statusCode());
        assertEquals(201, send("POST", "/api/loans", "{\"bookId\":" + b2 + ",\"memberId\":" + heavyReader + "}", STAFF_AUTH).statusCode());
        assertEquals(201, send("POST", "/api/loans", "{\"bookId\":" + b3 + ",\"memberId\":" + heavyReader + "}", STAFF_AUTH).statusCode());

        HttpResponse<String> fourth = send("POST", "/api/loans",
                "{\"bookId\":" + b4 + ",\"memberId\":" + heavyReader + "}", STAFF_AUTH);
        assertProblemJson(fourth, 409);
    }

    @Test
    void returnLoanReturns200AndDuplicateReturnReturns409() throws Exception {
        long bookId = createBook("Refactoring");
        long memberId = createMember("Martin", "martin");

        HttpResponse<String> loanRes = send("POST", "/api/loans",
                "{\"bookId\":" + bookId + ",\"memberId\":" + memberId + "}", STAFF_AUTH);
        assertEquals(201, loanRes.statusCode(), loanRes.body());
        long loanId = extractId(loanRes.body());

        HttpResponse<String> returned = send("POST", "/api/loans/" + loanId + "/return", null, STAFF_AUTH);
        assertEquals(200, returned.statusCode(), returned.body());
        assertTrue(returned.body().contains("\"returnedAt\""), returned.body());

        HttpResponse<String> secondReturn = send("POST", "/api/loans/" + loanId + "/return", null, STAFF_AUTH);
        assertProblemJson(secondReturn, 409);
    }

    @Test
    void parallelBorrowsOnLastCopyProduceExactlyOne201AndThree409s() throws Exception {
        long bookId = createBook("Contended Copy");
        int threads = 4;
        long[] members = new long[threads];
        for (int i = 0; i < threads; i++) {
            members[i] = createMember("Racer " + i, "racer" + i);
        }

        CyclicBarrier barrier = new CyclicBarrier(threads);
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Callable<HttpResponse<String>>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                long memberId = members[i];
                tasks.add(() -> {
                    barrier.await();
                    return send("POST", "/api/loans",
                            "{\"bookId\":" + bookId + ",\"memberId\":" + memberId + "}", STAFF_AUTH);
                });
            }

            List<Future<HttpResponse<String>>> futures = pool.invokeAll(tasks);
            int created = 0;
            int conflicts = 0;
            for (Future<HttpResponse<String>> f : futures) {
                HttpResponse<String> res = f.get();
                if (res.statusCode() == 201) {
                    created++;
                } else if (res.statusCode() == 409) {
                    assertProblemJson(res, 409);
                    conflicts++;
                } else {
                    assertEquals(409, res.statusCode(), "Unexpected status " + res.statusCode() + ": " + res.body());
                }
            }
            assertEquals(1, created, "Exactly one parallel borrow must win");
            assertEquals(threads - 1, conflicts, "All losing parallel borrows must get 409");
        }
    }
}
