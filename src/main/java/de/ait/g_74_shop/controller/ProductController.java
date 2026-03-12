package de.ait.g_74_shop.controller;

import de.ait.g_74_shop.dto.product.ProductDto;
import de.ait.g_74_shop.dto.product.ProductSaveDto;
import de.ait.g_74_shop.dto.product.ProductUpdateDto;
import de.ait.g_74_shop.service.interfaces.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/*
@RequestMapping("/products") - эта аннотация говорит Спрингу о том,
что если пришёл запрос на http://10.20.30.40:8080/products...
то этот запрос надо адресовать именно ProductController
 */
@RestController
@RequestMapping("/products")
@Tag(name = "Product controller", description = "Controller for various operations with Products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    //    Сохранить продукт в базе данных (при сохранении продукт автоматически считается активным).
    // POST -> http://10.20.30.40:8080/products -> ожидаем тело запроса
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save Product", description = "Save new Product to the Database")
    public ProductDto save(
            @RequestBody
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Body with new Product parameters")
            ProductSaveDto saveDto
    ) {
        return service.save(saveDto);
    }

    //    Вернуть все продукты из базы данных (активные).
    // GET -> http://10.20.30.40:8080/products
    @GetMapping
    public List<ProductDto> getAll() {
        return service.getAllActiveProducts();
    }

    //    Вернуть один продукт из базы данных по его идентификатору (если он активен).
    // GET -> http://10.20.30.40:8080/products/5
    @GetMapping("/{id}")
    public ProductDto getById(
            @PathVariable
            @Parameter(description = "Product ID to search")
            Long id
    ) {
        return service.getActiveProductById(id);
    }

    //    Изменить один продукт в базе данных по его идентификатору.
    // PUT -> http://10.20.30.40:8080/products/5 -> ожидаем тело с новыми значениями для апдейта
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody ProductUpdateDto updateDto) {
        service.update(id, updateDto);
    }

    //    Удалить продукт из базы данных по его идентификатору.
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable Long id) {
        service.deleteById(id);
    }

    //    Восстановить удалённый продукт в базе данных по его идентификатору.
    // PUT -> http://10.20.30.40:8080/products/5/restore
    @PutMapping("/{id}/restore")
    public void restoreById(@PathVariable Long id) {
        service.restoreById(id);
    }

    //    Вернуть общее количество продуктов в базе данных (активных).
    // GET -> http://10.20.30.40:8080/products/count
    @GetMapping("/count")
    public long getProductsCount() {
        return service.getAllActiveProductsCount();
    }

    //    Вернуть суммарную стоимость всех продуктов в базе данных (активных).
    // GET -> http://10.20.30.40:8080/products/total-cost
    @GetMapping("/total-cost")
    public BigDecimal getProductsTotalCost() {
        return service.getAllActiveProductsTotalCost();
    }

    //    Вернуть среднюю стоимость продукта в базе данных (из активных).
    @GetMapping("/avg-price")
    public BigDecimal getProductsAveragePrice() {
        return service.getAllActiveProductsAveragePrice();
    }

    // Добавить картинку к конкретному продукту по идентификатору
    // POST -> http://10.20.30.40:8080/products/7/image
    @PostMapping(value = "/{id}/image", consumes = "multipart/form-data")
    public void addImage(@PathVariable Long id, @RequestParam MultipartFile image) throws IOException {
        service.addImage(id, image);
    }
}
