package de.ait.g_74_shop.controller;

import de.ait.g_74_shop.constants.Constants;
import de.ait.g_74_shop.domain.Product;
import de.ait.g_74_shop.domain.User;
import de.ait.g_74_shop.domain.enums.Role;
import de.ait.g_74_shop.dto.product.ProductDto;
import de.ait.g_74_shop.dto.product.ProductSaveDto;
import de.ait.g_74_shop.repository.ProductRepository;
import de.ait.g_74_shop.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductControllerTestIT {

    @Autowired
    private TestRestTemplate httpClient;

    @Autowired
    private ProductRepository repository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Value("${KEY_PHRASE_ACCESS}")
    private String accessPhrase;

    private String adminAccessToken;

    // Повторяющиеся значения в разных методах рекомендуется выносить в константы
    private static final String PRODUCTS_RESOURCE = "/products";

    @Test
    public void shouldSaveProduct() {
        // Создаём ДТО для отправки в теле запроса
        ProductSaveDto saveDto = new ProductSaveDto();
        saveDto.setTitle("Test product");
        saveDto.setPrice(new BigDecimal("777.00"));

        HttpHeaders httpHeaders = new HttpHeaders();
        String tokenCookie = Constants.ACCESS_TOKEN_COOKIE_NAME + "=" + adminAccessToken;
        httpHeaders.add(HttpHeaders.COOKIE, tokenCookie);

        // Создаём сам запрос, вкладывая в него тело (ДТО)
        HttpEntity<ProductSaveDto> request = new HttpEntity<>(saveDto, httpHeaders);

        // Отправляем запрос и получаем ответ
        ResponseEntity<ProductDto> response = httpClient.postForEntity(
                PRODUCTS_RESOURCE, request, ProductDto.class
        );

        // Проверяем, правильный ли пришёл статус ответа
        assertEquals(HttpStatus.CREATED, response.getStatusCode(), "Response has unexpected status");

        // Проверяем, правильный ли ДТО пришёл в ответ
        ProductDto dto = response.getBody();
        assertNotNull(dto, "Response body shouldn't be null");
        assertNotNull(dto.getId(), "Returned product id shouldn't be null");
        assertEquals(saveDto.getTitle(), dto.getTitle(), "Returned product has incorrect title");
        assertEquals(saveDto.getPrice(), dto.getPrice(), "Returned product has incorrect price");

        // Проверяем, правильно ли продукт сохранён в базу данных
        Product savedProduct = repository.findByIdAndActiveTrue(dto.getId()).orElse(null);
        assertNotNull(savedProduct, "Product wasn't properly saved to the database");
        assertEquals(saveDto.getTitle(), savedProduct.getTitle(), "Saved product has incorrect title");
        assertEquals(saveDto.getPrice(), savedProduct.getPrice(), "Saved product has incorrect price");
    }

    @Test
    public void shouldReturn400WhenTitleIsEmpty() {
        ProductSaveDto saveDto = new ProductSaveDto();
        saveDto.setTitle("");
        saveDto.setPrice(new BigDecimal("777.00"));

        HttpEntity<ProductSaveDto> request = new HttpEntity<>(saveDto);

        ResponseEntity<String> response = httpClient.postForEntity(
                PRODUCTS_RESOURCE, request, String.class
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode(), "Response has unexpected status");

        String body = response.getBody();
        assertNotNull(body, "Response body shouldn't be null");
        assertTrue(body.contains("title"), "Response body doesn't contain expected message");
    }

    // Метод для заполнения БД тестовыми объектами перед каждым тестом
    @BeforeEach
    public void startUp() {
        Product activeTestProduct = new Product();
        activeTestProduct.setTitle("Active product");
        activeTestProduct.setPrice(new BigDecimal("111.00"));
        activeTestProduct.setActive(true);

        Product inactiveTestProduct = new Product();
        inactiveTestProduct.setTitle("Inactive product");
        inactiveTestProduct.setPrice(new BigDecimal("222.00"));
        inactiveTestProduct.setActive(false);

        repository.saveAll(List.of(activeTestProduct, inactiveTestProduct));
    }

    @BeforeEach
    public void setUp() {
        addUsersToDb();
        createAdminAccessToken();
    }

    private void createAdminAccessToken() {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + 60000);

        SecretKey accessKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(accessPhrase));

        adminAccessToken = Jwts.builder()
                .subject("admin@test.com")
                .expiration(expiration)
                .signWith(accessKey)
                .compact();
    }

    private void addUsersToDb() {
        User admin = new User();
        admin.setEmail("admin@test.com");
        admin.setPassword(passwordEncoder.encode("111"));
        admin.setName("Admin");
        admin.setRole(Role.ROLE_ADMIN);
        admin.setConfirmed(true);
        userRepository.save(admin);
    }

    // Метод для очистки БД после каждого теста
    @AfterEach
    public void cleanDatabase() {
        repository.deleteAll();
        userRepository.deleteAll();
    }
}
