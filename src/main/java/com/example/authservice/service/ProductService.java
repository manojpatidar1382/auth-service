package com.example.authservice.service;

import com.example.authservice.dto.PageResponse;
import com.example.authservice.dto.ProductRequest;
import com.example.authservice.dto.ProductResponse;
import com.example.authservice.entity.Product;
import com.example.authservice.exception.BadRequestException;
import com.example.authservice.exception.ResourceNotFoundException;
import com.example.authservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;
import java.util.TreeSet;

import static com.example.authservice.repository.ProductSpecifications.categoryEquals;
import static com.example.authservice.repository.ProductSpecifications.nameContains;
import static com.example.authservice.repository.ProductSpecifications.priceAtLeast;
import static com.example.authservice.repository.ProductSpecifications.priceAtMost;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "name", "category", "price", "quantity", "createdAt", "updatedAt");

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getProducts(String name, String category,
                                                     BigDecimal minPrice, BigDecimal maxPrice,
                                                     Pageable pageable) {
        validateSort(pageable.getSort());
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("minPrice cannot be greater than maxPrice");
        }

        Specification<Product> filters = Specification.allOf(
                nameContains(name), categoryEquals(category), priceAtLeast(minPrice), priceAtMost(maxPrice));

        return PageResponse.from(productRepository.findAll(filters, pageable).map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return ProductResponse.from(findProduct(id));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request, String username) {
        Product product = new Product();
        applyRequest(product, request);
        product.setCreatedBy(username);
        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findProduct(id);
        applyRequest(product, request);
        return ProductResponse.from(productRepository.saveAndFlush(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        productRepository.delete(findProduct(id));
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + id));
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setCategory(request.category() != null ? request.category().trim() : null);
        product.setPrice(request.price().setScale(2, RoundingMode.HALF_UP));
        product.setQuantity(request.quantity());
    }

    private void validateSort(Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new BadRequestException("Cannot sort by '" + order.getProperty()
                        + "'. Allowed fields: " + String.join(", ", new TreeSet<>(SORTABLE_FIELDS)));
            }
        }
    }
}
