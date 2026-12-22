package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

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
		Product product = new Product();
		applyCreateOrReplace(request.productName(), request.description(), request.categoryTags(), request.ownerId(), product);
		return toResponse(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> findAll() {
		return productRepository.findAll().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ProductResponse findById(@NotNull @Positive Long id) {
		return toResponse(findEntityById(id));
	}

	public ProductResponse replace(@NotNull @Positive Long id, @Valid @NotNull ProductReplaceRequest request) {
		Product product = findEntityById(id);
		applyCreateOrReplace(request.productName(), request.description(), request.categoryTags(), request.ownerId(), product);
		return toResponse(productRepository.save(product));
	}

	public ProductResponse patch(@NotNull @Positive Long id, @Valid @NotNull ProductPatchRequest request) {
		Product product = findEntityById(id);

		if (request.productName() != null) {
			product.setProductName(request.productName());
		}
		if (request.description() != null) {
			product.setDescription(request.description());
		}
		if (request.categoryTags() != null) {
			product.setCategoryTags(request.categoryTags());
		}
		if (request.ownerId() != null) {
			product.setSellerProfile(findSellerProfileById(request.ownerId()));
		}

		return toResponse(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> searchByTag(@NotBlank String tag) {
		return productRepository.findDistinctByTag(tag).stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> findByOwnerId(@NotNull @Positive Long ownerId) {
		findSellerProfileById(ownerId);
		return productRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
	}

	private Product findEntityById(Long id) {
		return productRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
	}

	private SellerProfile findSellerProfileById(Long id) {
		return sellerProfileRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile not found: " + id));
	}

	private void applyCreateOrReplace(String productName, String description, Set<String> categoryTags,
			Long ownerId, Product product) {
		product.setProductName(productName);
		product.setDescription(description);
		product.setCategoryTags(categoryTags);
		product.setSellerProfile(findSellerProfileById(ownerId));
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
