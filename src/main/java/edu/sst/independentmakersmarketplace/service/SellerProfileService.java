package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.EmailConflictException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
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
public class SellerProfileService {

	private final SellerProfileRepository sellerProfileRepository;

	public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
		this.sellerProfileRepository = sellerProfileRepository;
	}

	public SellerProfileResponse create(@Valid @NotNull SellerProfileCreateRequest request) {
		ensureEmailIsAvailable(request.contactEmail(), null);

		SellerProfile sellerProfile = new SellerProfile();
		applyCreateOrReplace(request.shopName(), request.contactEmail(), request.shopDescription(),
				request.makerCategoryTags(), sellerProfile);
		return toResponse(sellerProfileRepository.save(sellerProfile));
	}

	@Transactional(readOnly = true)
	public List<SellerProfileResponse> findAll() {
		return sellerProfileRepository.findAll().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public SellerProfileResponse findById(@NotNull @Positive Long id) {
		return toResponse(findEntityById(id));
	}

	public SellerProfileResponse replace(@NotNull @Positive Long id,
			@Valid @NotNull SellerProfileReplaceRequest request) {
		SellerProfile sellerProfile = findEntityById(id);
		ensureEmailIsAvailable(request.contactEmail(), id);
		applyCreateOrReplace(request.shopName(), request.contactEmail(), request.shopDescription(),
				request.makerCategoryTags(), sellerProfile);
		return toResponse(sellerProfileRepository.save(sellerProfile));
	}

	public SellerProfileResponse patch(@NotNull @Positive Long id,
			@Valid @NotNull SellerProfilePatchRequest request) {
		SellerProfile sellerProfile = findEntityById(id);

		if (request.shopName() != null) {
			sellerProfile.setShopName(request.shopName());
		}
		if (request.contactEmail() != null) {
			ensureEmailIsAvailable(request.contactEmail(), id);
			sellerProfile.setContactEmail(request.contactEmail());
		}
		if (request.shopDescription() != null) {
			sellerProfile.setShopDescription(request.shopDescription());
		}
		if (request.makerCategoryTags() != null) {
			sellerProfile.setMakerCategoryTags(request.makerCategoryTags());
		}

		return toResponse(sellerProfileRepository.save(sellerProfile));
	}

	@Transactional(readOnly = true)
	public List<SellerProfileResponse> searchByTag(@NotBlank String tag) {
		return sellerProfileRepository.findDistinctByTag(tag).stream().map(this::toResponse).toList();
	}

	private SellerProfile findEntityById(Long id) {
		return sellerProfileRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile not found: " + id));
	}

	private void ensureEmailIsAvailable(String email, Long currentId) {
		sellerProfileRepository.findByEmailIgnoreCase(email)
				.filter(existing -> !existing.getId().equals(currentId))
				.ifPresent(existing -> {
					throw new EmailConflictException(email);
				});
	}

	private void applyCreateOrReplace(String shopName, String contactEmail, String shopDescription,
			Set<String> makerCategoryTags, SellerProfile sellerProfile) {
		sellerProfile.setShopName(shopName);
		sellerProfile.setContactEmail(contactEmail);
		sellerProfile.setShopDescription(shopDescription);
		sellerProfile.setMakerCategoryTags(makerCategoryTags);
	}

	private SellerProfileResponse toResponse(SellerProfile sellerProfile) {
		return new SellerProfileResponse(
				sellerProfile.getId(),
				sellerProfile.getShopName(),
				sellerProfile.getContactEmail(),
				sellerProfile.getShopDescription(),
				Set.copyOf(sellerProfile.getMakerCategoryTags()));
	}
}
