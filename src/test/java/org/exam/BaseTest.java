package org.exam;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;

import static io.restassured.RestAssured.given;

public class BaseTest {

    protected static final String BASE_URL = "http://10.82.196.214:8085";
    protected static final String API_KEY = "bookstore-2026-secret";

    @BeforeAll
    public static void setup() {
        RestAssured.baseURI = BASE_URL;
    }

    protected Response postRequest(String endpoint, Object body) {
        return given()
                .header("X-API-Key", API_KEY)
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(endpoint);
    }

    protected Response patchRequest(String endpoint, Object body) {
        return given()
                .header("X-API-Key", API_KEY)
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .patch(endpoint);
    }

    protected Response deleteRequest(String endpoint) {
        return given()
                .header("X-API-Key", API_KEY)
                .when()
                .delete(endpoint);
    }
}