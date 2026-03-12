package de.ait.g_74_shop.service;

import de.ait.g_74_shop.domain.Product;
import de.ait.g_74_shop.dto.mapping.ProductMapper;
import de.ait.g_74_shop.dto.product.ProductDto;
import de.ait.g_74_shop.dto.product.ProductSaveDto;
import de.ait.g_74_shop.dto.product.ProductUpdateDto;
import de.ait.g_74_shop.exceptions.types.EntityNotFoundException;
import de.ait.g_74_shop.repository.ProductRepository;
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
import java.util.List;
import java.util.Objects;

/*
Что происходит при старте приложения:
1. Спринг сканирует приложение и находит интерфейсы JPA репозиториев.
2. Data JPA генерирует класс нашего интерфейса репозитория с методами,
   в которых прописаны все нужные SQL-запросы в базу.
3. Спринг создаёт объект этого класса (репозитория) и помещает его в Спринг контекст.
4. Спринг сканирует приложение и видит класс ProductServiceImpl, помеченный
   аннотацией @Service.
5. Спринг создаёт объект этого класса, при этом используя конструктор
   public ProductServiceImpl(ProductRepository repository) (потому что другого нет)
6. Спринг видит, что у конструктора есть входящий параметр ProductRepository repository.
7. Спринг извлекает из Спринг контекста объект репозитория и передаёт его в конструктор.
8. Конструктор записывает объект репозитория в поле
   private final ProductRepository repository;
 */

@Service
public class ProductServiceImpl implements ProductService {

    private final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final ProductRepository repository;
    private final ProductMapper mapper;
    private final FileService fileService;

    public ProductServiceImpl(ProductRepository repository, ProductMapper mapper, FileService fileService) {
        this.repository = repository;
        this.mapper = mapper;
        this.fileService = fileService;
    }

    @Override
    public ProductDto save(ProductSaveDto saveDto) {
        Objects.requireNonNull(saveDto, "ProductSaveDto cannot be null");

        Product entity = mapper.mapDtoToEntity(saveDto);
        entity.setActive(true);
        repository.save(entity);

        // Не всегда стоит логировать объект целиком, так как он может быть
        // очень большим. Иногда стоит логировать только определённые
        // параметры объекта или вообще только его идентификатор
        logger.info("Product saved to the database: {}", entity);

        return mapper.mapEntityToDto(entity);
    }

    @Override
    public List<ProductDto> getAllActiveProducts() {
        return repository.findAllByActiveTrue()
                .stream()
                .map(mapper::mapEntityToDto)
                .toList();
    }

    public Product getActiveEntityById(Long id) {
        Objects.requireNonNull(id, "Product id cannot be null");

        return repository.findByIdAndActiveTrue(id)
                .orElseThrow(
                        () -> new EntityNotFoundException(Product.class, id)
                );
    }

    @Override
    public ProductDto getActiveProductById(Long id) {
        return mapper.mapEntityToDto(getActiveEntityById(id));
    }

    @Override
    @Transactional
    public void update(Long id, ProductUpdateDto updateDto) {
        Objects.requireNonNull(id, "Product id cannot be null");
        Objects.requireNonNull(updateDto, "ProductUpdateDto cannot be null");

        repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(Product.class, id))
                .setPrice(updateDto.getNewPrice());

        logger.info("Product id {} updated, new price: {}", id, updateDto.getNewPrice());
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        getActiveEntityById(id).setActive(false);
        logger.info("Product id {} marked as inactive", id);
    }

    @Override
    @Transactional
    public void restoreById(Long id) {
        Objects.requireNonNull(id, "Product id cannot be null");

        repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(Product.class, id))
                .setActive(true);

        logger.info("Product id {} marked as active", id);
    }

    @Override
    public long getAllActiveProductsCount() {
        return repository.countByActiveTrue();
    }

    @Override
    public BigDecimal getAllActiveProductsTotalCost() {
        return repository.findAllByActiveTrue()
                .stream()
                .map(Product::getPrice)
                .reduce(BigDecimal::add)
                .orElse(BigDecimal.ZERO);
    }

    @Override
    public BigDecimal getAllActiveProductsAveragePrice() {
        long productsCount = getAllActiveProductsCount();

        if (productsCount == 0) {
            return BigDecimal.ZERO;
        }

        return getAllActiveProductsTotalCost().divide(
                BigDecimal.valueOf(productsCount),
                2,
                RoundingMode.HALF_UP
        );
    }

    @Override
    @Transactional
    public void addImage(Long id, MultipartFile image) throws IOException {
        Objects.requireNonNull(id, "Product id cannot be null");

        Product product = getActiveEntityById(id);
        String imageUrl = fileService.uploadAndGetUrl(image);
        product.setImageUrl(imageUrl);
    }
}
