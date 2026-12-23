package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Validated
@Transactional
public class ProductService {

	private final ProductRepository productRepository;
	private final SellerProfileRepository sellerProfileRepository;

	public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository) {
		this.productRepository = productRepository;
		this.sellerProfileRepository = sellerProfileRepository;
	}

	public ProductResponse create(@Valid @NotNull ProductCreateRequest request) {
		requireNonNullRequest(request);
		Product product = new Product();
		applyCreateOrReplace(request.productName(), request.description(), request.categoryTags(), request.ownerId(), product);
		return toResponse(productRepository.saveAndFlush(product));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse findAll(int page, int size) {
		return toPageResponse(productRepository.findAll(createPageable(page, size)));
	}

	@Transactional(readOnly = true)
	public ProductResponse findById(@NotNull @Positive Long id) {
		requirePositiveId(id, "Product id");
		return toResponse(findEntityById(id));
	}

	public ProductResponse replace(@NotNull @Positive Long id, @Valid @NotNull ProductReplaceRequest request) {
		requirePositiveId(id, "Product id");
		requireNonNullRequest(request);
		Product product = findEntityById(id);
		SellerProfile owner = findSellerProfileById(request.ownerId());
		product.setProductName(request.productName());
		product.setDescription(request.description());
		product.setCategoryTags(toTagSet(request.categoryTags()));
		product.setSellerProfile(owner);
		return toResponse(productRepository.saveAndFlush(product));
	}

	public ProductResponse patch(@NotNull @Positive Long id, @Valid @NotNull ProductPatchRequest request) {
		requirePositiveId(id, "Product id");
		requireNonNullRequest(request);
		Product product = findEntityById(id);

		// Validate all supplied fields and resolve owner before mutating the managed entity.
		if (request.hasProductName() && request.getProductName() == null) {
			throw new InvalidRequestException("productName must not be null");
		}
		if (request.hasDescription() && request.getDescription() == null) {
			throw new InvalidRequestException("description must not be null");
		}
		if (request.hasCategoryTags() && request.getCategoryTags() == null) {
			throw new InvalidRequestException("categoryTags must not be null");
		}
		SellerProfile resolvedOwner = null;
		if (request.hasOwnerId()) {
			if (request.getOwnerId() == null) {
				throw new InvalidRequestException("ownerId must not be null");
			}
			resolvedOwner = findSellerProfileById(request.getOwnerId());
		}

		if (request.hasProductName()) {
			product.setProductName(request.getProductName());
		}
		if (request.hasDescription()) {
			product.setDescription(request.getDescription());
		}
		if (request.hasCategoryTags()) {
			product.setCategoryTags(toTagSet(request.getCategoryTags()));
		}
		if (resolvedOwner != null) {
			product.setSellerProfile(resolvedOwner);
		}

		return toResponse(productRepository.saveAndFlush(product));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse searchByTag(@NotBlank String tag, int page, int size) {
		if (tag == null || tag.isBlank()) {
			throw new InvalidRequestException("tag must not be blank");
		}
		return toPageResponse(productRepository.findDistinctByTag(tag, createPageable(page, size)));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse findByOwnerId(@NotNull @Positive Long ownerId, int page, int size) {
		requirePositiveId(ownerId, "Owner id");
		Pageable pageable = createPageable(page, size);
		findSellerProfileById(ownerId);
		return toPageResponse(productRepository.findByOwner_Id(ownerId, pageable));
	}

	private Pageable createPageable(int page, int size) {
		if (page < 0) {
			throw new InvalidRequestException("page must be greater than or equal to 0");
		}
		if (size < 1 || size > 100) {
			throw new InvalidRequestException("size must be between 1 and 100");
		}
		return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
	}

	private ProductPageResponse toPageResponse(Page<Product> result) {
		List<ProductResponse> content = result.getContent().stream().map(this::toResponse).toList();
		long totalElements = result.getTotalElements();
		boolean emptyResult = totalElements == 0;
		return new ProductPageResponse(
				content,
				result.getNumber(),
				result.getSize(),
				totalElements,
				result.getTotalPages(),
				emptyResult || result.isFirst(),
				emptyResult || result.isLast());
	}

	private Product findEntityById(Long id) {
		return productRepository.findById(id)
				.orElseThrow(() -> new ProductNotFoundException(id));
	}

	private SellerProfile findSellerProfileById(Long id) {
		requirePositiveId(id, "Owner id");
		return sellerProfileRepository.findById(id)
				.orElseThrow(() -> new SellerProfileNotFoundException(id));
	}

	private void applyCreateOrReplace(String productName, String description, List<String> categoryTags,
			Long ownerId, Product product) {
		SellerProfile owner = findSellerProfileById(ownerId);
		product.setProductName(productName);
		product.setDescription(description);
		product.setCategoryTags(toTagSet(categoryTags));
		product.setSellerProfile(owner);
	}

	private void requirePositiveId(Long id, String label) {
		if (id == null || id <= 0) {
			throw new InvalidRequestException(label + " must be a positive number");
		}
	}

	private void requireNonNullRequest(Object request) {
		if (request == null) {
			throw new InvalidRequestException("Request body must not be null");
		}
	}

	private Set<String> toTagSet(List<String> tags) {
		return new LinkedHashSet<>(tags);
	}

	private ProductResponse toResponse(Product product) {
		return new ProductResponse(
				product.getId(),
				product.getProductName(),
				product.getDescription(),
				Set.copyOf(product.getCategoryTags()),
				product.getSellerProfile().getId());
	}
}
