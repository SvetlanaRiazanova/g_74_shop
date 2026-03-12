package de.ait.g_74_shop.service;

import de.ait.g_74_shop.domain.Cart;
import de.ait.g_74_shop.domain.Customer;
import de.ait.g_74_shop.domain.Position;
import de.ait.g_74_shop.domain.Product;
import de.ait.g_74_shop.dto.customer.CustomerDto;
import de.ait.g_74_shop.dto.customer.CustomerSaveDto;
import de.ait.g_74_shop.dto.customer.CustomerUpdateDto;
import de.ait.g_74_shop.dto.mapping.CustomerMapper;
import de.ait.g_74_shop.dto.position.PositionUpdateDto;
import de.ait.g_74_shop.exceptions.types.EntityNotFoundException;
import de.ait.g_74_shop.exceptions.types.EntityUpdateException;
import de.ait.g_74_shop.repository.CustomerRepository;
import de.ait.g_74_shop.service.interfaces.CustomerService;
import de.ait.g_74_shop.service.interfaces.FileService;
import de.ait.g_74_shop.service.interfaces.ProductService;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

@Service
public class CustomerServiceImpl implements CustomerService {

    private final Logger logger = LoggerFactory.getLogger(CustomerServiceImpl.class);

    private final CustomerRepository repository;
    private final ProductService productService;
    private final CustomerMapper mapper;
    private final FileService fileService;

    public CustomerServiceImpl(CustomerRepository repository, ProductService productService, CustomerMapper mapper, FileService fileService) {
        this.repository = repository;
        this.productService = productService;
        this.mapper = mapper;
        this.fileService = fileService;
    }

    @Override
    @Transactional
    public CustomerDto save(CustomerSaveDto saveDto) {
        Objects.requireNonNull(saveDto, "CustomerSaveDto cannot be null");

        Customer entity = mapper.mapDtoToEntity(saveDto);

        Cart cart = new Cart();
        cart.setCustomer(entity);
        entity.setCart(cart);

        entity.setActive(true);
        repository.save(entity);

        logger.info("Customer saved to the database: {}", entity);

        return mapper.mapEntityToDto(entity);
    }

    @Override
    public List<CustomerDto> getAllActiveCustomers() {
        return repository.findAllByActiveTrue()
                .stream()
                .map(mapper::mapEntityToDto)
                .toList();
    }

    private Customer getActiveEntityById(Long id) {
        Objects.requireNonNull(id, "Customer ID cannot be null");

        return repository.findByIdAndActiveTrue(id)
                .orElseThrow(
                        () -> new EntityNotFoundException(Customer.class, id)
                );
    }

    @Override
    public CustomerDto getActiveCustomerById(Long id) {
        return mapper.mapEntityToDto(getActiveEntityById(id));
    }

    @Override
    @Transactional
    public void update(Long id, CustomerUpdateDto updateDto) {
        Objects.requireNonNull(id, "Customer ID cannot be null");
        Objects.requireNonNull(updateDto, "CustomerUpdateDto cannot be null");

        repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(Customer.class, id))
                .setName(updateDto.getNewName());

        logger.info("Customer id {} updated, new name: {}", id, updateDto.getNewName());
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        getActiveEntityById(id).setActive(false);
        logger.info("Customer id {} marked as inactive", id);
    }

    @Override
    @Transactional
    public void restoreById(Long id) {
        Objects.requireNonNull(id, "Customer ID cannot be null");

        repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(Customer.class, id))
                .setActive(true);

        logger.info("Customer id {} marked as active", id);
    }

    @Override
    public long getAllActiveCustomersCount() {
        return repository.countByActiveTrue();
    }

    private List<Position> getCustomerActivePositions(Customer customer) {
        return customer.getCart()
                .getPositions()
                .stream()
                .filter(x -> x.getProduct().isActive())
                .toList();
    }

    private BigDecimal getPositionsTotalCost(List<Position> positions) {
        return positions.stream()
                .map(x -> x.getProduct().getPrice().multiply(BigDecimal.valueOf(x.getQuantity())))
                .reduce(BigDecimal::add)
                .orElse(BigDecimal.ZERO);
    }

    private int getProductsCountInPositions(List<Position> positions) {
        return positions.stream()
                .map(Position::getQuantity)
                .reduce(Integer::sum)
                .orElse(0);
    }

    @Override
    public BigDecimal getCustomerCartTotalCost(Long id) {
        Customer customer = getActiveEntityById(id);
        return getPositionsTotalCost(getCustomerActivePositions(customer));
    }

    @Override
    public BigDecimal getCustomerProductsAveragePrice(Long id) {
        Customer customer = getActiveEntityById(id);
        List<Position> activePositions = getCustomerActivePositions(customer);
        int productsQuantity = getProductsCountInPositions(activePositions);

        return productsQuantity == 0
                ? BigDecimal.ZERO
                : getPositionsTotalCost(activePositions).divide(
                BigDecimal.valueOf(productsQuantity),
                2,
                RoundingMode.HALF_UP
        );
    }

    @Override
    @Transactional
    public void addProductToCustomerCart(Long customerId, Long productId, PositionUpdateDto positionUpdateDto) {
        Objects.requireNonNull(positionUpdateDto, "PositionUpdateDto cannot be null");

        int quantity = positionUpdateDto.getQuantity();
        if (quantity < 1) {
            throw new EntityUpdateException("Position quantity should be greater than 0");
        }

        Customer customer = getActiveEntityById(customerId);
        Product product = productService.getActiveEntityById(productId);

        for (Position position : customer.getCart().getPositions()) {
            if (position.getProduct().equals(product)) {
                position.setQuantity(position.getQuantity() + quantity);

                logger.info("Customer id {}, position id {}, quantity added, new value: {}",
                        customerId, position.getId(), position.getQuantity());

                return;
            }
        }

        Cart cart = customer.getCart();
        Position position = new Position(product, quantity, cart);
        cart.getPositions().add(position);

        logger.info("Customer id {}, position added to cart: {}", customerId, position);
    }

    @Override
    @Transactional
    public void removeProductFromCustomerCart(Long customerId, Long productId, PositionUpdateDto positionUpdateDto) {
        Objects.requireNonNull(positionUpdateDto, "PositionUpdateDto cannot be null");

        int quantity = positionUpdateDto.getQuantity();
        if (quantity < 1) {
            throw new EntityUpdateException("Position quantity should be greater than 0");
        }

        Customer customer = getActiveEntityById(customerId);
        Product product = productService.getActiveEntityById(productId);

        Iterator<Position> iterator = customer.getCart().getPositions().iterator();
        while (iterator.hasNext()) {
            Position position = iterator.next();
            if (position.getProduct().equals(product)) {
                if (position.getQuantity() > quantity) {
                    position.setQuantity(position.getQuantity() - quantity);

                    logger.info("Customer id {}, position id {}, quantity reduced, new value: {}",
                            customerId, position.getId(), position.getQuantity());
                } else {
                    iterator.remove();

                    logger.info("Customer id {}, position removed from cart: {}", customerId, position);
                }
                break;
            }
        }
    }

    @Override
    @Transactional
    public void clearCustomerCart(Long id) {
        getActiveEntityById(id).getCart().getPositions().clear();
        logger.info("Customer id {}, cart cleared", id);
    }

    @Override
    @Transactional
    public void addAvatar(Long id, MultipartFile avatar) throws IOException {
        Objects.requireNonNull(id, "Product ID cannot be null");

        Customer customer = getActiveEntityById(id);
        String avatarUrl = fileService.uploadAndGetUrl(avatar);
        customer.setAvatarUrl(avatarUrl);
    }
}
