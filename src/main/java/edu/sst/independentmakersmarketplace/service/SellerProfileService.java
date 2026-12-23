package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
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
		requireNonNullRequest(request);
		ensureEmailIsAvailable(request.contactEmail(), null);

		SellerProfile sellerProfile = new SellerProfile();
		applyCreateOrReplace(request.shopName(), request.contactEmail(), request.shopDescription(),
				request.makerCategoryTags(), sellerProfile);
		return toResponse(saveProfile(sellerProfile, request.contactEmail()));
	}

	@Transactional(readOnly = true)
	public SellerProfilePageResponse findAll(int page, int size) {
		return toPageResponse(sellerProfileRepository.findAll(createPageable(page, size)));
	}

	@Transactional(readOnly = true)
	public SellerProfileResponse findById(@NotNull @Positive Long id) {
		requirePositiveId(id, "Seller profile id");
		return toResponse(findEntityById(id));
	}

	public SellerProfileResponse replace(@NotNull @Positive Long id,
			@Valid @NotNull SellerProfileReplaceRequest request) {
		requirePositiveId(id, "Seller profile id");
		requireNonNullRequest(request);
		SellerProfile sellerProfile = findEntityById(id);
		ensureEmailIsAvailable(request.contactEmail(), id);
		applyCreateOrReplace(request.shopName(), request.contactEmail(), request.shopDescription(),
				request.makerCategoryTags(), sellerProfile);
		return toResponse(saveProfile(sellerProfile, request.contactEmail()));
	}

	public SellerProfileResponse patch(@NotNull @Positive Long id,
			@Valid @NotNull SellerProfilePatchRequest request) {
		requirePositiveId(id, "Seller profile id");
		requireNonNullRequest(request);
		SellerProfile sellerProfile = findEntityById(id);

		// Validate email availability before mutating the managed entity.
		if (request.hasContactEmail()) {
			if (request.getContactEmail() == null) {
				throw new InvalidRequestException("contactEmail must not be null");
			}
			ensureEmailIsAvailable(request.getContactEmail(), id);
		}
		if (request.hasShopName() && request.getShopName() == null) {
			throw new InvalidRequestException("shopName must not be null");
		}
		if (request.hasShopDescription() && request.getShopDescription() == null) {
			throw new InvalidRequestException("shopDescription must not be null");
		}
		if (request.hasMakerCategoryTags() && request.getMakerCategoryTags() == null) {
			throw new InvalidRequestException("makerCategoryTags must not be null");
		}

		if (request.hasShopName()) {
			sellerProfile.setShopName(request.getShopName());
		}
		if (request.hasContactEmail()) {
			sellerProfile.setContactEmail(request.getContactEmail());
		}
		if (request.hasShopDescription()) {
			sellerProfile.setShopDescription(request.getShopDescription());
		}
		if (request.hasMakerCategoryTags()) {
			sellerProfile.setMakerCategoryTags(toTagSet(request.getMakerCategoryTags()));
		}

		String effectiveEmail = request.hasContactEmail() ? request.getContactEmail() : sellerProfile.getContactEmail();
		return toResponse(saveProfile(sellerProfile, effectiveEmail));
	}

	@Transactional(readOnly = true)
	public SellerProfilePageResponse searchByTag(@NotBlank String tag, int page, int size) {
		if (tag == null || tag.isBlank()) {
			throw new InvalidRequestException("tag must not be blank");
		}
		return toPageResponse(sellerProfileRepository.findDistinctByTag(tag, createPageable(page, size)));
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

	private SellerProfilePageResponse toPageResponse(Page<SellerProfile> result) {
		List<SellerProfileResponse> content = result.getContent().stream().map(this::toResponse).toList();
		long totalElements = result.getTotalElements();
		boolean emptyResult = totalElements == 0;
		return new SellerProfilePageResponse(
				content,
				result.getNumber(),
				result.getSize(),
				totalElements,
				result.getTotalPages(),
				emptyResult || result.isFirst(),
				emptyResult || result.isLast());
	}

	private SellerProfile findEntityById(Long id) {
		return sellerProfileRepository.findById(id)
				.orElseThrow(() -> new SellerProfileNotFoundException(id));
	}

	private void ensureEmailIsAvailable(String email, Long currentId) {
		if (email == null || email.isBlank()) {
			throw new InvalidRequestException("contactEmail must not be blank");
		}
		sellerProfileRepository.findByEmailIgnoreCase(email)
				.filter(existing -> !existing.getId().equals(currentId))
				.ifPresent(existing -> {
					throw new DuplicateSellerProfileEmailException(email);
				});
	}

	private SellerProfile saveProfile(SellerProfile sellerProfile, String email) {
		try {
			return sellerProfileRepository.saveAndFlush(sellerProfile);
		} catch (DataIntegrityViolationException ex) {
			if (isNormalizedEmailConstraintViolation(ex)) {
				throw new DuplicateSellerProfileEmailException(email, ex);
			}
			throw ex;
		}
	}

	private boolean isNormalizedEmailConstraintViolation(DataIntegrityViolationException ex) {
		Throwable cause = ex.getCause();
		while (cause != null) {
			if (cause instanceof ConstraintViolationException cve && cve.getConstraintName() != null) {
				String constraintName = cve.getConstraintName().toLowerCase(Locale.ROOT);
				if (constraintName.contains(SellerProfile.NORMALIZED_EMAIL_CONSTRAINT)) {
					return true;
				}
			}
			cause = cause.getCause();
		}
		return false;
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

	private void applyCreateOrReplace(String shopName, String contactEmail, String shopDescription,
			List<String> makerCategoryTags, SellerProfile sellerProfile) {
		sellerProfile.setShopName(shopName);
		sellerProfile.setContactEmail(contactEmail);
		sellerProfile.setShopDescription(shopDescription);
		sellerProfile.setMakerCategoryTags(toTagSet(makerCategoryTags));
	}

	private Set<String> toTagSet(List<String> tags) {
		return new LinkedHashSet<>(tags);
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
