package org.exam;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class BookApiTest extends BaseTest {

    private static int createdBookId;
    private static final String UNIQUE_ISBN = "978-5" + System.currentTimeMillis();
    private static final int EXISTING_ID = 1;

    // ==================== HELPER ====================
    private void waitABit() {
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ==================== СЦЕНАРИЙ 1: Полная проверка книги ====================

    @Test
    @Order(1)
    @DisplayName("1. Создать новую книгу (POST /books)")
    public void test1_CreateBook() {
        Map<String, Object> book = new HashMap<>();
        book.put("isbn", UNIQUE_ISBN);
        book.put("title", "Clean Code");
        book.put("author", "Robert Martin");
        book.put("price", 800);
        book.put("genre", "Education");

        Response response = postRequest("/books", book);
        response.then().statusCode(201)
                .body("isbn", equalTo(UNIQUE_ISBN));

        createdBookId = response.jsonPath().getInt("id");
        waitABit(); // Ждём, чтобы API сохранил книгу
        System.out.println("Created book ID: " + createdBookId);
    }

    @Test
    @Order(2)
    @DisplayName("2. Получить книгу по ID (GET /books/{id})")
    public void test2_GetById() {
        given()
                .when().get("/books/" + createdBookId)
                .then().statusCode(200)
                .body("id", equalTo(createdBookId));
    }

    @Test
    @Order(3)
    @DisplayName("3. Получить книгу по ISBN (GET /books/isbn/{isbn})")
    public void test3_GetByIsbn() {
        given()
                .when().get("/books/isbn/" + UNIQUE_ISBN)
                .then().statusCode(200)
                .body("isbn", equalTo(UNIQUE_ISBN));
    }

    @Test
    @Order(4)
    @DisplayName("4. Полностью обновить книгу (PUT /books/{id})")
    public void test4_FullUpdate() {
        Map<String, Object> book = new HashMap<>();
        book.put("isbn", UNIQUE_ISBN);
        book.put("title", "Clean Code - Updated");
        book.put("author", "Robert Martin");
        book.put("genre", "Tech");
        book.put("year", 2026);
        book.put("price", 900);
        book.put("stock", 50);
        book.put("rating", 5.0);
        book.put("pages", 464);

        given()
                .header("X-API-Key", API_KEY)
                .contentType(ContentType.JSON)
                .body(book)
                .when()
                .put("/books/" + createdBookId)
                .then()
                .statusCode(200)
                .body("title", equalTo("Clean Code - Updated"));

        waitABit();
    }

    @Test
    @Order(5)
    @DisplayName("5. Частично обновить книгу (PATCH /books/{id})")
    public void test5_PartialUpdate() {
        Map<String, Object> patch = new HashMap<>();
        patch.put("price", 999);

        patchRequest("/books/" + createdBookId, patch)
                .then().statusCode(200)
                .body("price", equalTo(999));
    }

    @Test
    @Order(6)
    @DisplayName("6. Проверить наличие (GET /books/{id}/stock)")
    public void test6_CheckStock() {
        given()
                .when().get("/books/" + createdBookId + "/stock")
                .then().statusCode(200)
                .body("inStock", is(true))
                .body("bookId", equalTo(createdBookId));
    }

    @Test
    @Order(7)
    @DisplayName("7. Удалить книгу (DELETE /books/{id})")
    public void test7_DeleteBook() {
        deleteRequest("/books/" + createdBookId).then().statusCode(204);

        // Проверяем, что книга удалена
        given()
                .when().get("/books/" + createdBookId)
                .then().statusCode(404);
    }

    // ==================== СЦЕНАРИЙ 2: Отзывы ====================

    @Test
    @Order(8)
    @DisplayName("8. Добавить отзыв (POST /books/{id}/reviews)")
    public void test8_AddReview() {
        Map<String, Object> review = new HashMap<>();
        review.put("rating", 5);
        review.put("comment", "Excellent!");
        review.put("reviewerName", "Student");

        given()
                .contentType(ContentType.JSON)
                .body(review)
                .when()
                .post("/books/" + EXISTING_ID + "/reviews")
                .then()
                .statusCode(201)
                .body("rating", equalTo(5));
    }

    @Test
    @Order(9)
    @DisplayName("9. Получить отзывы (GET /books/{id}/reviews)")
    public void test9_GetReviews() {
        given()
                .when().get("/books/" + EXISTING_ID + "/reviews")
                .then().statusCode(200)
                .body("reviews", notNullValue());
    }

    // ==================== СЦЕНАРИЙ 3: Фильтрация и пагинация ====================

    @Test
    @Order(10)
    @DisplayName("10. Получить книги с фильтрами (GET /books)")
    public void test10_GetWithFilters() {
        // Фильтр по жанру + пагинация
        given()
                .queryParam("genre", "Classic")
                .queryParam("page", 0)
                .queryParam("size", 5)
                .when()
                .get("/books")
                .then()
                .statusCode(200)
                .body("page", equalTo(0))
                .body("books", notNullValue());

        // Фильтр по цене
        given()
                .queryParam("minPrice", 100)
                .queryParam("maxPrice", 1000)
                .when()
                .get("/books")
                .then()
                .statusCode(200);
    }

    // ==================== НЕГАТИВНЫЕ КЕЙСЫ ====================

    @Test
    @Order(11)
    @DisplayName("11. Негативный: Ошибка 401 без ключа")
    public void test11_Unauthorized() {
        given()
                .contentType(ContentType.JSON)
                .body("{}")
                .when()
                .post("/books")
                .then()
                .statusCode(401);
    }

    @Test
    @Order(12)
    @DisplayName("12. Негативный: Дубликат ISBN → 409")
    public void test12_DuplicateIsbn() {
        Map<String, Object> book = new HashMap<>();
        book.put("isbn", "978-0141182803"); // ISBN книги 1984
        book.put("title", "Duplicate Book");
        book.put("author", "Some Author");
        book.put("price", 500);
        book.put("genre", "Fiction");

        given()
                .header("X-API-Key", API_KEY)
                .contentType(ContentType.JSON)
                .body(book)
                .when()
                .post("/books")
                .then()
                .statusCode(409)
                .body("error", containsString("already exists"));
    }
}