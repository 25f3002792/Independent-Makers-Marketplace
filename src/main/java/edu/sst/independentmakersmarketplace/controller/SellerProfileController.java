package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import jakarta.validation.Valid;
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

import java.util.List;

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
	public ResponseEntity<List<SellerProfileResponse>> findAll() {
		return ResponseEntity.ok(sellerProfileService.findAll());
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
	public ResponseEntity<List<SellerProfileResponse>> searchByTag(@RequestParam @NotBlank String tag) {
		return ResponseEntity.ok(sellerProfileService.searchByTag(tag));
	}
}
