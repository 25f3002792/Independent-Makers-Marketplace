package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/profiles")
public class SellerProfileController {

	private final SellerProfileService sellerProfileService;

	public SellerProfileController(SellerProfileService sellerProfileService) {
		this.sellerProfileService = sellerProfileService;
	}

	@PostMapping
	public ResponseEntity<SellerProfileResponse> create(
			@Valid @RequestBody SellerProfileCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(sellerProfileService.create(request));
	}

	@GetMapping
	public ResponseEntity<SellerProfilePageResponse> findAll(
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(sellerProfileService.findAll(page, size));
	}

	@GetMapping("/{id}")
	public ResponseEntity<SellerProfileResponse> findById(@PathVariable @Positive Long id) {
		return ResponseEntity.ok(sellerProfileService.findById(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<SellerProfileResponse> replace(@PathVariable @Positive Long id,
			@Valid @RequestBody SellerProfileReplaceRequest request) {
		return ResponseEntity.ok(sellerProfileService.replace(id, request));
	}

	@PatchMapping("/{id}")
	public ResponseEntity<SellerProfileResponse> patch(@PathVariable @Positive Long id,
			@Valid @RequestBody SellerProfilePatchRequest request) {
		return ResponseEntity.ok(sellerProfileService.patch(id, request));
	}

	@GetMapping("/search")
	public ResponseEntity<SellerProfilePageResponse> searchByTag(
			@RequestParam @NotBlank @TrimmedSize(min = 1, max = 40) String tag,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
		return ResponseEntity.ok(sellerProfileService.searchByTag(tag, page, size));
	}
}
