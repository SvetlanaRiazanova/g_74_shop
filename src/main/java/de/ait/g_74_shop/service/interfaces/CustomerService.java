package de.ait.g_74_shop.service.interfaces;

import de.ait.g_74_shop.dto.customer.CustomerDto;
import de.ait.g_74_shop.dto.customer.CustomerSaveDto;
import de.ait.g_74_shop.dto.customer.CustomerUpdateDto;
import de.ait.g_74_shop.dto.position.PositionUpdateDto;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

public interface CustomerService {

    CustomerDto save(CustomerSaveDto customer);
    List<CustomerDto> getAllActiveCustomers();
    CustomerDto getActiveCustomerById(Long id);
    void update(Long id, CustomerUpdateDto customer);
    void deleteById(Long id);
    void restoreById(Long id);
    long getAllActiveCustomersCount();
    BigDecimal getCustomerCartTotalCost(Long id);
    BigDecimal getCustomerProductsAveragePrice(Long id);
    void addProductToCustomerCart(Long customerId, Long productId, PositionUpdateDto positionUpdateDto);
    void removeProductFromCustomerCart(Long customerId, Long productId, PositionUpdateDto positionUpdateDto);
    void clearCustomerCart(Long id);
    void addAvatar(Long id, MultipartFile avatar) throws IOException;
}
