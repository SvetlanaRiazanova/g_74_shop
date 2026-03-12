package de.ait.g_74_shop.controller;

import de.ait.g_74_shop.dto.customer.CustomerDto;
import de.ait.g_74_shop.dto.customer.CustomerSaveDto;
import de.ait.g_74_shop.dto.customer.CustomerUpdateDto;
import de.ait.g_74_shop.dto.position.PositionUpdateDto;
import de.ait.g_74_shop.service.interfaces.CustomerService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerDto save(@RequestBody CustomerSaveDto saveDto) {
        return service.save(saveDto);
    }

    @GetMapping
    public List<CustomerDto> getAll() {
        return service.getAllActiveCustomers();
    }

    @GetMapping("/{id}")
    public CustomerDto getById(@PathVariable Long id) {
        return service.getActiveCustomerById(id);
    }

    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody CustomerUpdateDto updateDto) {
        service.update(id, updateDto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable Long id) {
        service.deleteById(id);
    }

    @PutMapping("/{id}/restore")
    public void restoreById(@PathVariable Long id) {
        service.restoreById(id);
    }

    @GetMapping("/count")
    public long getCustomersCount() {
        return service.getAllActiveCustomersCount();
    }

    @GetMapping("/{id}/cart/total-cost")
    public BigDecimal getCustomerCartTotalCost(@PathVariable Long id) {
        return service.getCustomerCartTotalCost(id);
    }

    @GetMapping("/{id}/cart/average-price")
    public BigDecimal getCustomerCartAveragePrice(@PathVariable Long id) {
        return service.getCustomerProductsAveragePrice(id);
    }

    @PostMapping("/{customerId}/cart/products/{productId}")
    public void addProductToCustomerCart(
            @PathVariable Long customerId,
            @PathVariable Long productId,
            @RequestBody PositionUpdateDto positionUpdateDto
    ) {
        service.addProductToCustomerCart(customerId, productId, positionUpdateDto);
    }

    @PutMapping("/{customerId}/cart/products/{productId}/remove")
    public void removeProductFromCustomerCart(
            @PathVariable Long customerId,
            @PathVariable Long productId,
            @RequestBody PositionUpdateDto positionUpdateDto
    ) {
        service.removeProductFromCustomerCart(customerId, productId, positionUpdateDto);
    }

    @DeleteMapping("/{id}/cart")
    public void clearCustomerCart(@PathVariable Long id) {
        service.clearCustomerCart(id);
    }

    @PostMapping(value = "/{id}/avatar", consumes = "multipart/form-data")
    public void addAvatar(@PathVariable Long id, @RequestParam MultipartFile avatar) throws IOException {
        service.addAvatar(id, avatar);
    }
}
